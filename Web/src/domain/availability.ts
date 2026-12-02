/**
 * Responsibility: compute the current state of a room (occupants, availability, "free until", noise)
 * from the data, the live feed and the simulated clock (SPEC §2–3).
 * @module
 */

import { isAlertActive, isBlockingAlert } from "@/domain/alerts";
import { findBuilding } from "@/domain/campus";
import { noiseLevel, type NoiseLevel } from "@/domain/noise";
import { parseTime } from "@/domain/time";
import type { Building, Campus, CampusAlert, LiveState, Room, ScheduleEntry, SimClock } from "@/domain/types";

/** Everything the room rules need to know about "now". */
export interface CampusState {
    campus: Campus;
    live: LiveState;
    clock: SimClock;
}

/** Why a room is unavailable. */
export type UnavailableReason = "closed" | "class" | "alert" | "full";

/** What ends a room's free period. */
export type FreeUntilCause = "class" | "alert" | "closing";

/** The derived state of one room right now. Fields that do not apply are `null`. */
export interface RoomStatus {
    room: Room;
    occupants: number;
    freeSeats: number;
    noiseDb: number;
    noiseLevel: NoiseLevel;
    classInProgress: ScheduleEntry | null;
    blockingAlert: CampusAlert | null;
    isAvailable: boolean;
    unavailableReason: UnavailableReason | null;
    /** Minutes since midnight when the free period ends; null when the room is not available. */
    freeUntil: number | null;
    freeUntilCause: FreeUntilCause | null;
    /** Minutes left before freeUntil; null when the room is not available. */
    minutesLeft: number | null;
    /** True when fewer than `rules.shortStayWarningMinutes` remain. */
    isShortStay: boolean;
}

/**
 * Lists a room's classes for one weekday, sorted by start time.
 * @param room The room.
 * @param day 1 = Monday … 7 = Sunday.
 * @returns The classes that day.
 */
export function scheduleForDay(room: Room, day: number): ScheduleEntry[] {
    const entries = room.schedule.filter((entry) => entry.day === day);
    entries.sort((first, second) => parseTime(first.start) - parseTime(second.start));
    return entries;
}

/**
 * Finds the class in progress in a room (start ≤ now < end, today).
 * @param room The room.
 * @param clock The simulated clock.
 * @returns The class in progress, or null.
 */
export function findClassInProgress(room: Room, clock: SimClock): ScheduleEntry | null {
    for (const entry of scheduleForDay(room, clock.day)) {
        if (parseTime(entry.start) <= clock.minutes && clock.minutes < parseTime(entry.end)) return entry;
    }
    return null;
}

/**
 * Checks whether a building is open now.
 * @param building The building.
 * @param clock The simulated clock.
 * @returns True between its opening and closing times.
 */
export function isBuildingOpen(building: Building, clock: SimClock): boolean {
    return parseTime(building.open) <= clock.minutes && clock.minutes < parseTime(building.close);
}

/**
 * Finds when a free room stops being free: the earliest of the next class today, the start of the
 * next alert that would block it, and the building's closing time.
 * @param room The room.
 * @param building The room's building.
 * @param alerts Every alert.
 * @param clock The simulated clock.
 * @returns The end time and its cause.
 */
export function computeFreeUntil(
    room: Room,
    building: Building,
    alerts: readonly CampusAlert[],
    clock: SimClock,
): { minutes: number; cause: FreeUntilCause } {
    let minutes = parseTime(building.close);
    let cause: FreeUntilCause = "closing";

    for (const entry of scheduleForDay(room, clock.day)) {
        const start = parseTime(entry.start);
        if (start > clock.minutes && start < minutes) {
            minutes = start;
            cause = "class";
        }
    }

    for (const alert of alerts) {
        const start = parseTime(alert.start);
        if (!isBlockingAlert(alert, room.buildingId, room.floor)) continue;
        if (start > clock.minutes && start < minutes) {
            minutes = start;
            cause = "alert";
        }
    }

    return { minutes, cause };
}

/**
 * Computes the full state of a room now.
 * @param state The campus data, live feed and clock.
 * @param room The room.
 * @returns The room's status.
 * @throws Error when the room's building is missing from the data.
 */
export function computeRoomStatus(state: CampusState, room: Room): RoomStatus {
    const { campus, live, clock } = state;
    const building = findBuilding(campus, room.buildingId);
    if (building === null) throw new Error("Unknown building for room: " + room.id);

    const classInProgress = findClassInProgress(room, clock);
    // a class in progress replaces the live head count with the class's enrolment
    const occupants =
        classInProgress !== null
            ? Math.min(classInProgress.enrolled, room.capacityMax)
            : (live.occupants[room.id] ?? room.occupants);
    const noiseDb = live.noiseDb[room.id] ?? room.noiseDb;
    const blockingAlert =
        campus.alerts.find(
            (alert) => isAlertActive(alert, clock) && isBlockingAlert(alert, room.buildingId, room.floor),
        ) ?? null;

    let unavailableReason: UnavailableReason | null = null;
    if (!isBuildingOpen(building, clock)) unavailableReason = "closed";
    else if (classInProgress !== null) unavailableReason = "class";
    else if (blockingAlert !== null) unavailableReason = "alert";
    else if (occupants >= room.capacityMax) unavailableReason = "full";

    const isAvailable = unavailableReason === null;
    const status: RoomStatus = {
        room,
        occupants,
        freeSeats: Math.max(0, room.capacityMax - occupants),
        noiseDb,
        noiseLevel: noiseLevel(campus.rules, noiseDb),
        classInProgress,
        blockingAlert,
        isAvailable,
        unavailableReason,
        freeUntil: null,
        freeUntilCause: null,
        minutesLeft: null,
        isShortStay: false,
    };
    if (!isAvailable) return status;

    const freeUntil = computeFreeUntil(room, building, campus.alerts, clock);
    const minutesLeft = freeUntil.minutes - clock.minutes;
    status.freeUntil = freeUntil.minutes;
    status.freeUntilCause = freeUntil.cause;
    status.minutesLeft = minutesLeft;
    status.isShortStay = minutesLeft < campus.rules.shortStayWarningMinutes;
    return status;
}

/**
 * Computes the status of several rooms.
 * @param state The campus data, live feed and clock.
 * @param rooms The rooms.
 * @returns One status per room, in the same order.
 */
export function computeRoomStatuses(state: CampusState, rooms: readonly Room[]): RoomStatus[] {
    return rooms.map((room) => computeRoomStatus(state, room));
}

/** The French text for each unavailability reason. */
export const UNAVAILABLE_LABELS: Readonly<Record<UnavailableReason, string>> = {
    closed: "Pavillon fermé",
    class: "Cours en cours",
    alert: "Fermée (alerte)",
    full: "Complète",
};

/** The French text for each cause ending a free period. */
export const FREE_UNTIL_CAUSE_LABELS: Readonly<Record<FreeUntilCause, string>> = {
    class: "un cours commence",
    alert: "une alerte commence",
    closing: "le pavillon ferme",
};
