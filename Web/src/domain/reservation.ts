/**
 * Responsibility: the rules of the simulated booking (SPEC §4.6): which start times and durations
 * are allowed, overlap detection and reservation numbers.
 * @module
 */

import type { RandomSource } from "@/domain/live";
import type { Rules, SimClock } from "@/domain/types";

/** A booking made by the user. Times are minutes since midnight on `dateKey`. */
export interface Reservation {
    id: string;
    roomId: string;
    dateKey: string;
    start: number;
    end: number;
    people: number;
    /** Real time (epoch ms) the booking was made. */
    createdAt: number;
}

export const RESERVATION_PREFIX = "RES-";
export const RESERVATION_CODE_LENGTH = 6;
/** No 0/O or 1/I, so the number can be read aloud without mistakes. */
const RESERVATION_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

/**
 * Lists the possible start times today: "now" (rounded up to the minute), then every
 * `rules.reservation.stepMinutes` boundary, as long as a minimum-length booking still fits before
 * `freeUntil`.
 * @param rules The rules from campus.json.
 * @param clock The simulated clock.
 * @param freeUntil When the room stops being free (minutes since midnight).
 * @returns The start times; empty when even the shortest booking no longer fits.
 */
export function startSlotOptions(rules: Rules, clock: SimClock, freeUntil: number): number[] {
    const { minMinutes, stepMinutes } = rules.reservation;
    const now = Math.ceil(clock.minutes);
    const slots: number[] = [];
    if (now + minMinutes <= freeUntil) slots.push(now);

    let slot = Math.floor(now / stepMinutes) * stepMinutes + stepMinutes;
    while (slot + minMinutes <= freeUntil) {
        slots.push(slot);
        slot += stepMinutes;
    }
    return slots;
}

/**
 * Lists the allowed durations from a start time: min to max in steps, never past `freeUntil`.
 * @param rules The rules from campus.json.
 * @param start The start time (minutes since midnight).
 * @param freeUntil When the room stops being free.
 * @returns The durations in minutes; empty when none fits.
 */
export function durationOptions(rules: Rules, start: number, freeUntil: number): number[] {
    const { minMinutes, maxMinutes, stepMinutes } = rules.reservation;
    const durations: number[] = [];
    for (let duration = minMinutes; duration <= maxMinutes; duration += stepMinutes) {
        if (start + duration > freeUntil) break;
        durations.push(duration);
    }
    return durations;
}

/**
 * Lists the allowed group sizes for a room.
 * @param capacityMin The room's minimum.
 * @param capacityMax The room's maximum.
 * @returns capacityMin…capacityMax.
 */
export function peopleOptions(capacityMin: number, capacityMax: number): number[] {
    const options: number[] = [];
    for (let people = capacityMin; people <= capacityMax; people++) options.push(people);
    return options;
}

/**
 * Checks whether two bookings on the same day overlap in time. Touching ends (10:00–11:00 and
 * 11:00–12:00) do not overlap.
 * @param first The first booking.
 * @param second The second booking.
 * @returns True when they overlap.
 */
export function isOverlapping(
    first: Pick<Reservation, "dateKey" | "start" | "end">,
    second: Pick<Reservation, "dateKey" | "start" | "end">,
): boolean {
    return first.dateKey === second.dateKey && first.start < second.end && second.start < first.end;
}

/**
 * Finds an existing booking of the user that overlaps a new one, in any room: a person cannot be in
 * two rooms at once (user 4 booked twice on Prélude without noticing).
 * @param reservations The user's bookings.
 * @param candidate The booking being made.
 * @returns The first overlapping booking, or null.
 */
export function findOverlap(
    reservations: readonly Reservation[],
    candidate: Pick<Reservation, "dateKey" | "start" | "end">,
): Reservation | null {
    return reservations.find((reservation) => isOverlapping(reservation, candidate)) ?? null;
}

/**
 * Creates a reservation number such as "RES-7KQ2MX".
 * @param random The random source.
 * @returns The reservation number.
 */
export function createReservationId(random: RandomSource): string {
    let code = "";
    for (let index = 0; index < RESERVATION_CODE_LENGTH; index++) {
        code += RESERVATION_ALPHABET[Math.floor(random() * RESERVATION_ALPHABET.length)];
    }
    return RESERVATION_PREFIX + code;
}

/**
 * Checks whether a booking is over.
 * @param reservation The booking.
 * @param clock The simulated clock.
 * @returns True when its end has passed.
 */
export function isReservationPast(reservation: Reservation, clock: SimClock): boolean {
    if (reservation.dateKey !== clock.dateKey) return reservation.dateKey < clock.dateKey;

    return reservation.end <= clock.minutes;
}

/**
 * Checks whether a booking is happening now.
 * @param reservation The booking.
 * @param clock The simulated clock.
 * @returns True between its start and end today.
 */
export function isReservationOngoing(reservation: Reservation, clock: SimClock): boolean {
    return (
        reservation.dateKey === clock.dateKey && reservation.start <= clock.minutes && clock.minutes < reservation.end
    );
}
