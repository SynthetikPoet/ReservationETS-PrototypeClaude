/**
 * Responsibility: the home-screen room filters, as a Strategy pattern: each filter is a `RoomFilter`
 * strategy, and `applyRoomFilters` runs the selected ones over the available rooms (SPEC §4.1).
 * @module
 */

import type { RoomStatus } from "@/domain/availability";
import { isQuietLevel } from "@/domain/noise";

/** Strategy interface: one way of narrowing the list of rooms. */
export interface RoomFilter {
    /** Stable id, used as a key in the UI. */
    readonly id: FilterId;
    /** Short French label for the chip. */
    readonly label: string;
    /** One line saying exactly what the filter guarantees (user 2 was unsure). */
    readonly description: string;
    /**
     * Checks whether a room passes this filter.
     * @param status The room's current status.
     * @returns True when the room matches.
     */
    matches(status: RoomStatus): boolean;
}

/** The ids of the four filters. */
export type FilterId = "solo" | "quiet" | "team" | "outlets";

/** Which filters the user turned on. */
export interface FilterSelection {
    solo: boolean;
    quiet: boolean;
    team: boolean;
    outlets: boolean;
    teamSize: number;
}

/** "Seul": at least one free seat. */
export class SoloRoomFilter implements RoomFilter {
    readonly id = "solo";
    readonly label = "Seul";
    readonly description = "Au moins 1 place libre";

    matches(status: RoomStatus): boolean {
        return status.freeSeats >= 1;
    }
}

/** "Au calme": the noise measured now is Silencieux or Calme. */
export class QuietRoomFilter implements RoomFilter {
    readonly id = "quiet";
    readonly label = "Au calme";
    readonly description = "Niveau sonore Silencieux ou Calme en ce moment";

    matches(status: RoomStatus): boolean {
        return isQuietLevel(status.noiseLevel);
    }
}

/** "En équipe (N)": room for the whole team, and the room accepts a group that size. */
export class TeamRoomFilter implements RoomFilter {
    readonly id = "team";
    readonly label: string;
    readonly description: string;
    private readonly teamSize: number;

    /**
     * Creates the filter for a team size.
     * @param teamSize Number of people in the team.
     */
    constructor(teamSize: number) {
        this.teamSize = teamSize;
        this.label = `En équipe (${teamSize})`;
        this.description = `Au moins ${teamSize} places libres`;
    }

    matches(status: RoomStatus): boolean {
        const room = status.room;
        return (
            status.freeSeats >= this.teamSize && room.capacityMin <= this.teamSize && this.teamSize <= room.capacityMax
        );
    }
}

/** "Prises électriques": enough free outlets (one, or one per teammate). */
export class OutletRoomFilter implements RoomFilter {
    readonly id = "outlets";
    readonly label = "Prises électriques";
    readonly description: string;
    private readonly minimumOutlets: number;

    /**
     * Creates the filter for a number of outlets.
     * @param minimumOutlets Free outlets needed.
     */
    constructor(minimumOutlets: number) {
        this.minimumOutlets = minimumOutlets;
        this.description = minimumOutlets === 1 ? "Au moins 1 prise libre" : `Au moins ${minimumOutlets} prises libres`;
    }

    matches(status: RoomStatus): boolean {
        return status.room.outletsFree >= this.minimumOutlets;
    }
}

/**
 * Creates an empty selection.
 * @param defaultTeamSize `rules.defaultTeamSize`.
 * @returns A selection with every filter off.
 */
export function emptySelection(defaultTeamSize: number): FilterSelection {
    return { solo: false, quiet: false, team: false, outlets: false, teamSize: defaultTeamSize };
}

/**
 * Checks whether any filter is on.
 * @param selection The selection.
 * @returns True when at least one filter is on.
 */
export function hasActiveFilter(selection: FilterSelection): boolean {
    return selection.solo || selection.quiet || selection.team || selection.outlets;
}

/**
 * Builds the strategies for the filters that are on. With "En équipe", the outlet filter asks for one
 * outlet per teammate.
 * @param selection The selection.
 * @returns The active strategies.
 */
export function buildRoomFilters(selection: FilterSelection): RoomFilter[] {
    const filters: RoomFilter[] = [];
    if (selection.solo) filters.push(new SoloRoomFilter());
    if (selection.quiet) filters.push(new QuietRoomFilter());
    if (selection.team) filters.push(new TeamRoomFilter(selection.teamSize));
    if (selection.outlets) filters.push(new OutletRoomFilter(selection.team ? selection.teamSize : 1));
    return filters;
}

/**
 * Keeps the available rooms that pass every filter (context of the Strategy pattern).
 * @param statuses The rooms' statuses.
 * @param filters The strategies to apply (all must match).
 * @returns The matching statuses.
 */
export function applyRoomFilters(statuses: readonly RoomStatus[], filters: readonly RoomFilter[]): RoomStatus[] {
    return statuses.filter((status) => status.isAvailable && filters.every((filter) => filter.matches(status)));
}
