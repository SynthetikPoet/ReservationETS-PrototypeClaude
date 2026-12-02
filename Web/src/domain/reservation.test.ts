import { describe, expect, it } from "vitest";

import {
    createReservationId,
    durationOptions,
    findOverlap,
    isReservationPast,
    startSlotOptions,
    type Reservation,
} from "@/domain/reservation";
import { parseTime } from "@/domain/time";
import { clockAt, TEST_RULES } from "@/domain/testing/fixtures";

/**
 * Creates a booking on the fixture date.
 * @param start "HH:mm".
 * @param end "HH:mm".
 * @returns The booking.
 */
function booking(start: string, end: string): Reservation {
    return {
        id: "RES-AAAAAA",
        roomId: "B-2504",
        dateKey: "2026-11-30",
        start: parseTime(start),
        end: parseTime(end),
        people: 2,
        createdAt: 0,
    };
}

describe("durations", () => {
    it("goFrom30MinTo4HoursInSteps", () => {
        const durations = durationOptions(TEST_RULES, parseTime("09:00"), parseTime("23:00"));
        expect(durations).toEqual([30, 60, 90, 120, 150, 180, 210, 240]);
    });

    it("neverGoPastFreeUntil", () => {
        // 14:10 -> 15:30 leaves 80 min: 30 and 60 fit, 90 does not
        expect(durationOptions(TEST_RULES, parseTime("14:10"), parseTime("15:30"))).toEqual([30, 60]);
    });

    it("areEmptyWhenEvenTheMinimumDoesNotFit", () => {
        expect(durationOptions(TEST_RULES, parseTime("15:10"), parseTime("15:30"))).toEqual([]);
    });
});

describe("start slots", () => {
    it("startWithNowThenTheNextHalfHours", () => {
        const slots = startSlotOptions(TEST_RULES, clockAt("14:10"), parseTime("15:45"));
        expect(slots).toEqual([parseTime("14:10"), parseTime("14:30"), parseTime("15:00")]);
    });

    it("dropNowWhenTheMinimumNoLongerFits", () => {
        expect(startSlotOptions(TEST_RULES, clockAt("15:10"), parseTime("15:30"))).toEqual([]);
    });
});

describe("overlap", () => {
    const existing = [booking("10:00", "11:00")];

    it("detectsAnOverlapInAnyRoom", () => {
        const candidate = { ...booking("10:30", "11:30"), roomId: "A-1030" };
        expect(findOverlap(existing, candidate)?.id).toBe("RES-AAAAAA");
    });

    it("acceptsTouchingBookings", () => {
        expect(findOverlap(existing, booking("11:00", "12:00"))).toBeNull();
    });

    it("ignoresOtherDays", () => {
        expect(findOverlap(existing, { ...booking("10:00", "11:00"), dateKey: "2026-12-01" })).toBeNull();
    });
});

describe("reservation number", () => {
    it("isRESAndSixCharacters", () => {
        let seed = 0;
        const id = createReservationId(() => (seed++ % 10) / 10);
        expect(id).toMatch(/^RES-[A-Z2-9]{6}$/);
    });
});

describe("past bookings", () => {
    it("areOverOnceTheirEndHasPassed", () => {
        expect(isReservationPast(booking("10:00", "11:00"), clockAt("11:00"))).toBe(true);
        expect(isReservationPast(booking("10:00", "11:00"), clockAt("10:59"))).toBe(false);
    });
});
