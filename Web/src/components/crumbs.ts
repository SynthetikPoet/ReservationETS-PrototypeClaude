/**
 * Responsibility: build the breadcrumb trail and the URLs for each place, so every screen names
 * places the same way.
 * @module
 */

import type { Crumb } from "@/components/Breadcrumbs";
import type { Building, Floor, Room } from "@/domain/types";

/**
 * Gets the URL of a building.
 * @param building The building.
 * @returns The path.
 */
export function buildingHref(building: Building): string {
    return `/pavillon/${building.id}`;
}

/**
 * Gets the URL of a floor.
 * @param building The building.
 * @param floor The floor number.
 * @returns The path.
 */
export function floorHref(building: Building, floor: number): string {
    return `/pavillon/${building.id}/etage/${floor}`;
}

/**
 * Gets the URL of a room.
 * @param room The room.
 * @returns The path.
 */
export function roomHref(room: Room): string {
    return `/salle/${room.id}`;
}

/**
 * Builds the trail down to a place. Pass only the levels that apply; the deepest one given (or
 * `current`) is the current page.
 * @param building The building, or null.
 * @param floor The floor, or null.
 * @param room The room, or null.
 * @param current The label of a page below the room (e.g. "Itinéraire"), or null.
 * @returns The trail.
 */
export function placeCrumbs(
    building: Building | null,
    floor: Floor | null,
    room: Room | null,
    current: string | null,
): Crumb[] {
    const crumbs: Crumb[] = [{ label: "Accueil", href: "/" }];
    if (building !== null) crumbs.push({ label: building.name, href: buildingHref(building) });
    if (building !== null && floor !== null)
        crumbs.push({ label: floor.label, href: floorHref(building, floor.floor) });
    if (room !== null) crumbs.push({ label: room.id, href: roomHref(room) });
    if (current !== null) crumbs.push({ label: current, href: null });

    // the deepest level is the current page, so it is not a link
    crumbs[crumbs.length - 1] = { ...crumbs[crumbs.length - 1], href: null };
    return crumbs;
}
