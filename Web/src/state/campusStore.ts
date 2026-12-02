/**
 * Responsibility: subject of the Observer pattern for the client: holds the simulated clock, the
 * live feed, favorites, reservations and the home filters, and notifies React when they change.
 *
 * It is a lazy Singleton (Singleton pattern), created on the first client read. The server always sees
 * `SERVER_SNAPSHOT` (not ready), so time-dependent values are only computed in the browser and
 * hydration never mismatches.
 * @module
 */

import { CAMPUS } from "@/domain/campus";
import { resolveClock } from "@/domain/clock";
import { emptySelection, type FilterSelection } from "@/domain/filters";
import { createLiveState, driftLiveState } from "@/domain/live";
import { createReservationId, findOverlap, type Reservation } from "@/domain/reservation";
import type { LiveState, SimClock } from "@/domain/types";

/** What components read. Immutable: every change creates a new snapshot. */
export interface CampusSnapshot {
    isReady: boolean;
    /** null until the store runs in the browser. */
    clock: SimClock | null;
    live: LiveState | null;
    /** Real time (epoch ms) at the last tick, to say "il y a 2 min". 0 until ready. */
    nowMs: number;
    favorites: readonly string[];
    reservations: readonly Reservation[];
    filters: FilterSelection;
}

/** A booking before it gets its number. */
export type ReservationDraft = Omit<Reservation, "id" | "createdAt">;

/** Called when the snapshot changes. */
export type CampusObserver = () => void;

const FAVORITES_KEY = "reservationets.favorites";
const RESERVATIONS_KEY = "reservationets.reservations";
/** The clock and "il y a …" text move more often than the data drifts. */
const CLOCK_TICK_MS = 5_000;
const MS_PER_SECOND = 1_000;

export const SERVER_SNAPSHOT: CampusSnapshot = {
    isReady: false,
    clock: null,
    live: null,
    nowMs: 0,
    favorites: [],
    reservations: [],
    filters: emptySelection(CAMPUS.rules.defaultTeamSize),
};

/**
 * Reads a JSON array from localStorage, ignoring anything broken.
 * @param key The storage key.
 * @returns The stored array, or an empty array.
 */
function readStoredArray<T>(key: string): T[] {
    try {
        const raw = window.localStorage.getItem(key);
        if (raw === null) return [];

        const parsed: unknown = JSON.parse(raw);
        return Array.isArray(parsed) ? (parsed as T[]) : [];
    } catch {
        // private mode or corrupted data: start empty rather than crash the app
        return [];
    }
}

/**
 * Writes a value to localStorage, ignoring quota or privacy errors.
 * @param key The storage key.
 * @param value The value to store.
 */
function writeStored(key: string, value: unknown): void {
    try {
        window.localStorage.setItem(key, JSON.stringify(value));
    } catch {
        // the app still works for this session without persistence
    }
}

/**
 * The store: subject of the Observer pattern (`subscribe` adds an observer, `update` notifies them all).
 * Use `getCampusStore()`; there is one per browser tab.
 */
export class CampusStore {
    private snapshot: CampusSnapshot;
    private readonly observers: Set<CampusObserver> = new Set<CampusObserver>();
    private readonly sessionStart: Date;
    private clockTimer: ReturnType<typeof setInterval> | null = null;
    private liveTimer: ReturnType<typeof setInterval> | null = null;

    /** Creates the store from the device's time and saved data. Browser only. */
    constructor() {
        this.sessionStart = new Date();
        const nowMs = this.sessionStart.getTime();
        this.snapshot = {
            isReady: true,
            clock: resolveClock(this.sessionStart, this.sessionStart),
            live: createLiveState(CAMPUS, nowMs),
            nowMs,
            favorites: readStoredArray<string>(FAVORITES_KEY),
            reservations: readStoredArray<Reservation>(RESERVATIONS_KEY),
            filters: emptySelection(CAMPUS.rules.defaultTeamSize),
        };
    }

    /**
     * Gets the current snapshot.
     * @returns The snapshot.
     */
    getSnapshot(): CampusSnapshot {
        return this.snapshot;
    }

    /**
     * Adds an observer; the timers run while at least one observer is attached.
     * @param observer Called on every change.
     * @returns A function that removes the observer.
     */
    subscribe(observer: CampusObserver): () => void {
        this.observers.add(observer);
        this.startTimers();
        return () => {
            this.observers.delete(observer);
            if (this.observers.size === 0) this.stopTimers();
        };
    }

    /** Forces a new reading of the live feed now (the "Actualiser" button). */
    refresh(): void {
        const nowMs = Date.now();
        const live = this.snapshot.live ?? createLiveState(CAMPUS, nowMs);
        this.update({ live: driftLiveState(live, CAMPUS, Math.random, nowMs), ...this.timeFields(nowMs) });
    }

    /**
     * Stars or unstars a room.
     * @param roomId The room id.
     */
    toggleFavorite(roomId: string): void {
        const favorites = this.snapshot.favorites.includes(roomId)
            ? this.snapshot.favorites.filter((id) => id !== roomId)
            : [...this.snapshot.favorites, roomId];
        writeStored(FAVORITES_KEY, favorites);
        this.update({ favorites });
    }

    /**
     * Books a room, unless the user already has a booking at that time. The store gives the
     * reservation its number and creation time.
     * @param draft The room, date, times and group size.
     * @returns The saved booking, or the existing overlapping booking that prevented it.
     */
    addReservation(draft: ReservationDraft): { saved: Reservation | null; overlap: Reservation | null } {
        const overlap = findOverlap(this.snapshot.reservations, draft);
        if (overlap !== null) return { saved: null, overlap };

        const saved: Reservation = { ...draft, id: createReservationId(Math.random), createdAt: Date.now() };
        const reservations = [...this.snapshot.reservations, saved];
        writeStored(RESERVATIONS_KEY, reservations);
        this.update({ reservations });
        return { saved, overlap: null };
    }

    /**
     * Cancels a booking.
     * @param reservationId The reservation number.
     */
    cancelReservation(reservationId: string): void {
        const reservations = this.snapshot.reservations.filter((reservation) => reservation.id !== reservationId);
        writeStored(RESERVATIONS_KEY, reservations);
        this.update({ reservations });
    }

    /**
     * Replaces the home filters.
     * @param filters The new selection.
     */
    setFilters(filters: FilterSelection): void {
        this.update({ filters });
    }

    private timeFields(nowMs: number): Pick<CampusSnapshot, "clock" | "nowMs"> {
        return { clock: resolveClock(new Date(nowMs), this.sessionStart), nowMs };
    }

    private update(changes: Partial<CampusSnapshot>): void {
        this.snapshot = { ...this.snapshot, ...changes };
        for (const observer of this.observers) observer();
    }

    private startTimers(): void {
        if (this.clockTimer !== null) return;

        this.clockTimer = setInterval(() => this.update(this.timeFields(Date.now())), CLOCK_TICK_MS);
        this.liveTimer = setInterval(() => this.refresh(), CAMPUS.rules.liveRefreshSeconds * MS_PER_SECOND);
    }

    private stopTimers(): void {
        if (this.clockTimer !== null) clearInterval(this.clockTimer);
        if (this.liveTimer !== null) clearInterval(this.liveTimer);
        this.clockTimer = null;
        this.liveTimer = null;
    }
}

// Singleton pattern: the one instance, created lazily by getCampusStore()
let instance: CampusStore | null = null;

/**
 * Gets the store, creating it on first use (Singleton pattern). Browser only.
 * @returns The single store.
 */
export function getCampusStore(): CampusStore {
    if (instance === null) {
        instance = new CampusStore();
    }
    return instance;
}
