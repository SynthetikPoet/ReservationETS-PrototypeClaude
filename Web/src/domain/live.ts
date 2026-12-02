/**
 * Responsibility: simulate the "live" occupancy feed: start from the file's values, then drift every
 * `rules.liveRefreshSeconds` (SPEC §2).
 * @module
 */

import type { Campus, LiveState } from "@/domain/types";

/** Each extra person in a room adds about this much noise. */
export const NOISE_DB_PER_PERSON = 1.5;

/** A source of random numbers in [0, 1), injected so tests can be deterministic. */
export type RandomSource = () => number;

/** The drift options: one person leaves, nobody moves, one person arrives. */
const DRIFT_STEPS: readonly number[] = [-1, 0, 1];

/**
 * Creates the live state from the file's values.
 * @param campus The campus data.
 * @param updatedAt The real time (epoch ms) of this first reading.
 * @returns The initial live state.
 */
export function createLiveState(campus: Campus, updatedAt: number): LiveState {
    const occupants: Record<string, number> = {};
    const noiseDb: Record<string, number> = {};
    for (const room of campus.rooms) {
        occupants[room.id] = room.occupants;
        noiseDb[room.id] = room.noiseDb;
    }
    return { occupants, noiseDb, updatedAt };
}

/**
 * Moves every room by −1, 0 or +1 occupant (kept within 0…capacityMax). Noise follows the head count
 * relative to the file's baseline, so it stays near realistic values instead of wandering off.
 * @param state The current live state; it is not changed.
 * @param campus The campus data.
 * @param random The random source.
 * @param updatedAt The real time (epoch ms) of this update.
 * @returns The new live state.
 */
export function driftLiveState(state: LiveState, campus: Campus, random: RandomSource, updatedAt: number): LiveState {
    const occupants: Record<string, number> = {};
    const noiseDb: Record<string, number> = {};
    for (const room of campus.rooms) {
        const step = DRIFT_STEPS[Math.floor(random() * DRIFT_STEPS.length)];
        const current = state.occupants[room.id] ?? room.occupants;
        const next = Math.min(room.capacityMax, Math.max(0, current + step));
        occupants[room.id] = next;
        noiseDb[room.id] = Math.round(room.noiseDb + (next - room.occupants) * NOISE_DB_PER_PERSON);
    }
    return { occupants, noiseDb, updatedAt };
}
