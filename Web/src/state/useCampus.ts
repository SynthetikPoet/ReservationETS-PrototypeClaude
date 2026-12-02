"use client";

/**
 * Responsibility: React hooks that observe the campus store and derive the room rules' input from it.
 *
 * Observer side of the Observer pattern: `useSyncExternalStore` subscribes each component to the store
 * and re-renders it when the store notifies.
 * @module
 */

import { useMemo, useSyncExternalStore } from "react";

import type { CampusState } from "@/domain/availability";
import { CAMPUS } from "@/domain/campus";
import { getCampusStore, SERVER_SNAPSHOT, type CampusSnapshot, type CampusStore } from "@/state/campusStore";

const subscribe = (observer: () => void): (() => void) => getCampusStore().subscribe(observer);
const getSnapshot = (): CampusSnapshot => getCampusStore().getSnapshot();
const getServerSnapshot = (): CampusSnapshot => SERVER_SNAPSHOT;

/**
 * Observes the store snapshot. On the server and during hydration it is `SERVER_SNAPSHOT`.
 * @returns The current snapshot.
 */
export function useCampusSnapshot(): CampusSnapshot {
    return useSyncExternalStore(subscribe, getSnapshot, getServerSnapshot);
}

/**
 * Builds the input of the domain rules from the snapshot.
 * @returns The campus state, or null until the store is ready in the browser.
 */
export function useCampusState(): CampusState | null {
    const snapshot = useCampusSnapshot();
    const { live, clock } = snapshot;
    return useMemo(() => (live === null || clock === null ? null : { campus: CAMPUS, live, clock }), [live, clock]);
}

/**
 * Gets the store for its actions (refresh, favorites, reservations). Call only from event handlers.
 * @returns The store.
 */
export function campusActions(): CampusStore {
    return getCampusStore();
}
