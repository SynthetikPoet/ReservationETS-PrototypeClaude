/**
 * Responsibility: classify how crowded a building or floor is (SPEC §3), the Index Santé way:
 * green "Calme", yellow "Moyen", red "Plein".
 * @module
 */

import type { Rules } from "@/domain/types";

/** The three crowding levels, from emptiest to fullest. */
export type CrowdingLevel = "calm" | "moderate" | "full";

/** The French label of each level. Shown next to the color so color is never the only signal. */
export const CROWDING_LABELS: Readonly<Record<CrowdingLevel, string>> = {
    calm: "Calme",
    moderate: "Moyen",
    full: "Plein",
};

/** Occupancy of a group of rooms. `ratio` is 0 when the group has no capacity. */
export interface Crowding {
    occupants: number;
    capacity: number;
    ratio: number;
    level: CrowdingLevel;
}

/**
 * Picks the level for an occupancy ratio using `rules.crowding`.
 * @param rules The rules from campus.json.
 * @param ratio Occupants divided by capacity.
 * @returns The crowding level.
 */
export function crowdingLevel(rules: Rules, ratio: number): CrowdingLevel {
    if (ratio < rules.crowding.greenBelow) return "calm";
    if (ratio < rules.crowding.yellowBelow) return "moderate";

    return "full";
}

/**
 * Computes the crowding of a group of rooms: Σ occupants / Σ capacityMax.
 * @param rules The rules from campus.json.
 * @param rooms The rooms, each with its current occupants and maximum capacity.
 * @returns The crowding of the group.
 */
export function computeCrowding(rules: Rules, rooms: readonly { occupants: number; capacityMax: number }[]): Crowding {
    let occupants = 0;
    let capacity = 0;
    for (const room of rooms) {
        occupants += room.occupants;
        capacity += room.capacityMax;
    }

    const ratio = capacity === 0 ? 0 : occupants / capacity;
    return { occupants, capacity, ratio, level: crowdingLevel(rules, ratio) };
}

/**
 * Formats a ratio as a whole percentage, e.g. "62 %" (French spacing).
 * @param ratio The ratio.
 * @returns The percentage text.
 */
export function formatPercent(ratio: number): string {
    return `${Math.round(ratio * 100)} %`;
}
