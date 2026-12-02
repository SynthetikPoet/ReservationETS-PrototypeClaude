/**
 * Responsibility: build the walking route to a room: numbered steps from the building entrance and
 * the path to draw on the floor plan (SPEC §4.5).
 * @module
 */

import { roomsOfFloor } from "@/domain/campus";
import type { Building, Campus, Floor, Room } from "@/domain/types";

/** A point on the 0–100 floor plan. */
export interface PlanPoint {
    x: number;
    y: number;
}

/** Which side of the corridor a room is on, walking away from the elevator. */
export type CorridorSide = "left" | "right";

/** The route to a room. */
export interface Itinerary {
    steps: string[];
    /** Elevator → corridor → door, in plan coordinates. */
    path: PlanPoint[];
    side: CorridorSide;
    /** 1 for the first door on that side, 2 for the second, … */
    doorIndex: number;
}

const SIDE_LABELS: Readonly<Record<CorridorSide, string>> = { left: "gauche", right: "droite" };
const GROUND_FLOOR = 1;
/** Space between the elevator and the start of the drawn route, in plan units. */
const ROUTE_GAP = 2;

/**
 * Finds the corridor side of a room. The plan is drawn with the elevator on the left, so rooms above
 * the corridor are on the walker's left and rooms below are on the right.
 * @param room The room.
 * @param floor The room's floor.
 * @returns The side.
 */
export function corridorSide(room: Room, floor: Floor): CorridorSide {
    const roomCenterY = room.plan.y + room.plan.h / 2;
    const corridorCenterY = floor.corridor.y + floor.corridor.h / 2;
    return roomCenterY < corridorCenterY ? "left" : "right";
}

/**
 * Formats an ordinal in French: 1re, 2e, 3e…
 * @param position The position, from 1.
 * @returns The ordinal.
 */
function frenchOrdinal(position: number): string {
    return position === 1 ? "1re" : `${position}e`;
}

/**
 * Builds the route from the entrance of the building to the room.
 * @param campus The campus data.
 * @param building The room's building.
 * @param floor The room's floor.
 * @param room The destination.
 * @returns The steps and the path to draw.
 */
export function buildItinerary(campus: Campus, building: Building, floor: Floor, room: Room): Itinerary {
    const side = corridorSide(room, floor);
    const roomCenterX = room.plan.x + room.plan.w / 2;
    const corridorCenterY = floor.corridor.y + floor.corridor.h / 2;
    const doorY = side === "left" ? room.plan.y + room.plan.h : room.plan.y;

    // count doors on the same side that come before this one, walking away from the elevator
    let doorIndex = 1;
    for (const other of roomsOfFloor(campus, floor)) {
        if (other.id === room.id || corridorSide(other, floor) !== side) continue;
        if (other.plan.x + other.plan.w / 2 < roomCenterX) doorIndex++;
    }

    const steps: string[] = [`${building.name} : utilisez l'accès « ${building.entrance} ».`];
    if (floor.floor === GROUND_FLOOR) {
        steps.push(`Restez au ${floor.label} et rendez-vous devant l'ascenseur, au début du corridor.`);
    } else {
        steps.push(`Prenez l'ascenseur jusqu'au ${floor.label}.`);
    }
    steps.push("Dos à l'ascenseur, suivez le corridor principal tout droit.");
    steps.push(`Comptez les portes à ${SIDE_LABELS[side]} : c'est la ${frenchOrdinal(doorIndex)} porte.`);
    steps.push(`La salle ${room.id} est sur votre ${SIDE_LABELS[side]}.`);

    const path: PlanPoint[] = [
        // the route starts at the elevator door, beside it, so the elevator label stays readable
        { x: floor.elevator.x + floor.elevator.w + ROUTE_GAP, y: corridorCenterY },
        { x: roomCenterX, y: corridorCenterY },
        { x: roomCenterX, y: doorY },
    ];
    return { steps, path, side, doorIndex };
}
