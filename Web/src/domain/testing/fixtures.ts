/**
 * Responsibility: build small, readable campus fixtures for the domain tests.
 * @module
 */

import { createLiveState } from "@/domain/live";
import type { CampusState } from "@/domain/availability";
import type { Building, Campus, CampusAlert, Room, Rules, SimClock } from "@/domain/types";
import { parseTime } from "@/domain/time";

/** The same thresholds as shared/campus.json, copied so tests don't move when the data is regenerated. */
export const TEST_RULES: Rules = {
    crowding: { greenBelow: 0.5, yellowBelow: 0.8 },
    noise: { silentBelowDb: 40, quietBelowDb: 50, moderateBelowDb: 60 },
    reservation: { minMinutes: 30, maxMinutes: 240, stepMinutes: 30 },
    shortStayWarningMinutes: 30,
    defaultTeamSize: 4,
    liveRefreshSeconds: 30,
};

/**
 * Creates a room with sensible defaults.
 * @param overrides The fields to change.
 * @returns The room.
 */
export function makeRoom(overrides: Partial<Room> = {}): Room {
    return {
        id: "B-2504",
        buildingId: "B",
        floor: 2,
        number: "2504",
        kind: "team",
        kindLabel: "Salle de travail d'équipe",
        capacityMin: 2,
        capacityMax: 8,
        occupants: 2,
        noiseDb: 45,
        outlets: 8,
        outletsFree: 4,
        reservable: true,
        features: [],
        plan: { x: 35, y: 5, w: 26, h: 35 },
        schedule: [],
        ...overrides,
    };
}

/**
 * Creates a building whose single floor holds the given rooms.
 * @param rooms The rooms.
 * @param overrides The fields to change.
 * @returns The building.
 */
export function makeBuilding(rooms: Room[], overrides: Partial<Building> = {}): Building {
    return {
        id: "B",
        name: "Pavillon B",
        shortName: "B",
        entrance: "Entrée rue Peel",
        map: { x: 50, y: 50 },
        open: "07:00",
        close: "23:00",
        floors: [
            {
                floor: 2,
                label: "2e étage",
                elevator: { x: 0, y: 45, w: 5, h: 10 },
                corridor: { x: 0, y: 42, w: 100, h: 16 },
                roomIds: rooms.map((room) => room.id),
            },
        ],
        ...overrides,
    };
}

/**
 * Creates a campus with one building.
 * @param rooms The rooms.
 * @param alerts The alerts.
 * @returns The campus.
 */
export function makeCampus(rooms: Room[], alerts: CampusAlert[] = []): Campus {
    return { generatedWith: "test", rules: TEST_RULES, buildings: [makeBuilding(rooms)], rooms, alerts };
}

/**
 * Creates a clock on a weekday at a given time.
 * @param time "HH:mm".
 * @param day 1 = Monday (default).
 * @returns The clock.
 */
export function clockAt(time: string, day: number = 1): SimClock {
    return { day, minutes: parseTime(time), dateKey: "2026-11-30", isDemo: false };
}

/**
 * Creates the full state for a campus at a time, with the file's occupants.
 * @param campus The campus.
 * @param time "HH:mm".
 * @returns The state.
 */
export function stateAt(campus: Campus, time: string): CampusState {
    return { campus, live: createLiveState(campus, 0), clock: clockAt(time) };
}

/**
 * Creates an alert.
 * @param overrides The fields to change.
 * @returns The alert.
 */
export function makeAlert(overrides: Partial<CampusAlert> = {}): CampusAlert {
    return {
        id: "AL-T",
        severity: "critical",
        title: "Test",
        message: "Test",
        buildingId: "B",
        floor: null,
        start: "13:00",
        end: "13:30",
        ...overrides,
    };
}
