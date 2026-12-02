/**
 * Responsibility: give typed access to the bundled campus data and look up buildings, floors and rooms.
 *
 * Lookups return `null` when nothing matches.
 * @module
 */

import campusData from "@/data/campus.json";
import type { Building, Campus, Floor, Room } from "@/domain/types";

/** The bundled data from shared/campus.json (copied by `npm run sync-data`). */
export const CAMPUS: Campus = campusData as Campus;

/**
 * Finds a building by id.
 * @param campus The campus data.
 * @param buildingId The building id, e.g. "B".
 * @returns The building, or null.
 */
export function findBuilding(campus: Campus, buildingId: string): Building | null {
    return campus.buildings.find((building) => building.id === buildingId) ?? null;
}

/**
 * Finds a floor of a building.
 * @param building The building.
 * @param floorNumber The floor number.
 * @returns The floor, or null.
 */
export function findFloor(building: Building, floorNumber: number): Floor | null {
    return building.floors.find((floor) => floor.floor === floorNumber) ?? null;
}

/**
 * Finds a room by id.
 * @param campus The campus data.
 * @param roomId The room id, e.g. "B-2504".
 * @returns The room, or null.
 */
export function findRoom(campus: Campus, roomId: string): Room | null {
    return campus.rooms.find((room) => room.id === roomId) ?? null;
}

/**
 * Lists the rooms of a building, in floor order.
 * @param campus The campus data.
 * @param buildingId The building id.
 * @returns The rooms of the building.
 */
export function roomsOfBuilding(campus: Campus, buildingId: string): Room[] {
    return campus.rooms.filter((room) => room.buildingId === buildingId);
}

/**
 * Gets the label of a room's floor, e.g. "2e étage".
 * @param campus The campus data.
 * @param room The room.
 * @returns The floor label, or null when the floor is missing from the data.
 */
export function floorLabelOf(campus: Campus, room: Room): string | null {
    const building = findBuilding(campus, room.buildingId);
    if (building === null) return null;

    return findFloor(building, room.floor)?.label ?? null;
}

/**
 * Lists the rooms of one floor, in the floor's own order.
 * @param campus The campus data.
 * @param floor The floor.
 * @returns The rooms on that floor.
 */
export function roomsOfFloor(campus: Campus, floor: Floor): Room[] {
    const rooms: Room[] = [];
    for (const roomId of floor.roomIds) {
        const room = findRoom(campus, roomId);
        if (room !== null) rooms.push(room);
    }
    return rooms;
}
