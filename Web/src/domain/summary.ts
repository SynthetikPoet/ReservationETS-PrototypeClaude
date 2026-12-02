/**
 * Responsibility: summarize a building or a floor for the cards of the home and building screens:
 * crowding, free rooms (optionally filtered) and active alerts.
 *
 * Facade pattern: one call runs availability, alerts, crowding and filters in order, so the views don't
 * have to.
 * @module
 */

import { activeAlertsAt } from "@/domain/alerts";
import { computeRoomStatuses, type CampusState, type RoomStatus } from "@/domain/availability";
import { roomsOfBuilding, roomsOfFloor } from "@/domain/campus";
import { computeCrowding, type Crowding } from "@/domain/crowding";
import { applyRoomFilters, type RoomFilter } from "@/domain/filters";
import type { Building, CampusAlert, Floor } from "@/domain/types";

/** What a building or floor card shows. */
export interface PlaceSummary {
    crowding: Crowding;
    statuses: RoomStatus[];
    /** Available rooms that also pass the filters (all available rooms when no filter is on). */
    freeRooms: RoomStatus[];
    activeAlerts: CampusAlert[];
}

/**
 * Builds a summary from room statuses.
 * @param state The campus data, live feed and clock.
 * @param statuses The statuses of the rooms of the place.
 * @param filters The active filters.
 * @param activeAlerts The alerts active on the place.
 * @returns The summary.
 */
function summarize(
    state: CampusState,
    statuses: RoomStatus[],
    filters: readonly RoomFilter[],
    activeAlerts: CampusAlert[],
): PlaceSummary {
    const crowding = computeCrowding(
        state.campus.rules,
        statuses.map((status) => ({ occupants: status.occupants, capacityMax: status.room.capacityMax })),
    );
    return { crowding, statuses, freeRooms: applyRoomFilters(statuses, filters), activeAlerts };
}

/**
 * Summarizes a building.
 * @param state The campus data, live feed and clock.
 * @param building The building.
 * @param filters The active filters (may be empty).
 * @returns The building's summary.
 */
export function summarizeBuilding(
    state: CampusState,
    building: Building,
    filters: readonly RoomFilter[],
): PlaceSummary {
    const statuses = computeRoomStatuses(state, roomsOfBuilding(state.campus, building.id));
    const alerts = activeAlertsAt(state.campus.alerts, state.clock, building.id, null);
    return summarize(state, statuses, filters, alerts);
}

/**
 * Summarizes one floor.
 * @param state The campus data, live feed and clock.
 * @param building The floor's building.
 * @param floor The floor.
 * @param filters The active filters (may be empty).
 * @returns The floor's summary.
 */
export function summarizeFloor(
    state: CampusState,
    building: Building,
    floor: Floor,
    filters: readonly RoomFilter[],
): PlaceSummary {
    const statuses = computeRoomStatuses(state, roomsOfFloor(state.campus, floor));
    const alerts = activeAlertsAt(state.campus.alerts, state.clock, building.id, floor.floor);
    return summarize(state, statuses, filters, alerts);
}
