/**
 * Responsibility: find rooms and buildings from free text ("B-2504", "2504", "bibliothèque",
 * "équipe"), so a user can jump straight to a room (user 3).
 * @module
 */

import type { Building, Campus, Room } from "@/domain/types";

/** One search hit. Higher `score` = better match. */
export type SearchResult =
    | { kind: "room"; room: Room; building: Building; score: number }
    | { kind: "building"; building: Building; score: number };

/** Match strengths; an exact room id always beats a loose word match. */
const SCORE_EXACT_ID = 100;
const SCORE_EXACT_NUMBER = 90;
const SCORE_ID_PREFIX = 70;
const SCORE_ID_CONTAINS = 50;
const SCORE_BUILDING = 40;
const SCORE_ROOM_IN_BUILDING = 20;
const SCORE_KIND = 30;

/** Default number of results shown under the search bar. */
export const DEFAULT_SEARCH_LIMIT = 8;

/**
 * Normalizes text for comparison: lowercase, no accents, no spaces or dashes.
 * @param text The text.
 * @returns The normalized text.
 */
export function normalizeSearchText(text: string): string {
    return text
        .normalize("NFD")
        .replace(/[̀-ͯ]/g, "")
        .toLowerCase()
        .replace(/[\s\-_.]/g, "");
}

/**
 * Checks whether a query names a building: its id, short name or full name.
 * @param building The building.
 * @param query The normalized query.
 * @returns True when the query names the building.
 */
function isBuildingMatch(building: Building, query: string): boolean {
    const names = [building.id, building.shortName, building.name, "pavillon" + building.id].map(normalizeSearchText);
    return names.some((name) => name === query || (query.length >= 3 && name.includes(query)));
}

/**
 * Scores one room against the query.
 * @param room The room.
 * @param building The room's building.
 * @param query The normalized query.
 * @returns The score, or 0 when the room does not match.
 */
function scoreRoom(room: Room, building: Building, query: string): number {
    const id = normalizeSearchText(room.id);
    if (id === query) return SCORE_EXACT_ID;
    if (room.number === query) return SCORE_EXACT_NUMBER;
    if (id.startsWith(query) && /\d/.test(query)) return SCORE_ID_PREFIX;
    if (room.number.startsWith(query) || (query.length >= 2 && /\d/.test(query) && id.includes(query)))
        return SCORE_ID_CONTAINS;
    if (query.length >= 3 && normalizeSearchText(room.kindLabel).includes(query)) return SCORE_KIND;
    if (isBuildingMatch(building, query)) return SCORE_ROOM_IN_BUILDING;

    return 0;
}

/**
 * Searches the campus.
 * @param campus The campus data.
 * @param rawQuery What the user typed.
 * @param limit The maximum number of results.
 * @returns The best results first; empty for a blank query.
 */
export function searchCampus(campus: Campus, rawQuery: string, limit: number = DEFAULT_SEARCH_LIMIT): SearchResult[] {
    const query = normalizeSearchText(rawQuery);
    if (query.length === 0) return [];

    const results: SearchResult[] = [];
    for (const building of campus.buildings) {
        if (isBuildingMatch(building, query)) results.push({ kind: "building", building, score: SCORE_BUILDING });
    }

    const buildingsById = new Map<string, Building>(campus.buildings.map((building) => [building.id, building]));
    for (const room of campus.rooms) {
        const building = buildingsById.get(room.buildingId);
        if (building === undefined) continue;

        const score = scoreRoom(room, building, query);
        if (score > 0) results.push({ kind: "room", room, building, score });
    }

    results.sort((first, second) => second.score - first.score);
    return results.slice(0, limit);
}
