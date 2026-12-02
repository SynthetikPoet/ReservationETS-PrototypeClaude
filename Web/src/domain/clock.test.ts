import { describe, expect, it } from "vitest";

import { resolveClock } from "@/domain/clock";
import { parseTime } from "@/domain/time";

// 2026-11-30 is a Monday
const MONDAY = (hours: number, minutes: number = 0): Date => new Date(2026, 10, 30, hours, minutes);
const MS_PER_HOUR = 3_600_000;

describe("resolveClock", () => {
    it("usesTheRealTimeDuringServiceHours", () => {
        const clock = resolveClock(MONDAY(10, 15), MONDAY(10, 15));
        expect(clock).toMatchObject({ day: 1, minutes: parseTime("10:15"), dateKey: "2026-11-30", isDemo: false });
    });

    it("switchesToTodayAt1430EarlyOnAWeekday", () => {
        const clock = resolveClock(MONDAY(6, 59), MONDAY(6, 59));
        expect(clock).toMatchObject({ day: 1, minutes: parseTime("14:30"), dateKey: "2026-11-30", isDemo: true });
    });

    it("switchesToTheNextDayAt1430AfterClosing", () => {
        const clock = resolveClock(MONDAY(23, 0), MONDAY(23, 0));
        expect(clock).toMatchObject({ day: 2, dateKey: "2026-12-01", isDemo: true });
    });

    it("skipsTheWeekend", () => {
        const saturday = new Date(2026, 11, 5, 12, 0);
        const fridayNight = new Date(2026, 11, 4, 23, 30);

        expect(resolveClock(saturday, saturday)).toMatchObject({ day: 1, dateKey: "2026-12-07", isDemo: true });
        expect(resolveClock(fridayNight, fridayNight)).toMatchObject({ day: 1, dateKey: "2026-12-07" });
    });

    it("keepsMovingAfterTheDemoStarts", () => {
        const start = MONDAY(23, 30);
        const clock = resolveClock(new Date(start.getTime() + MS_PER_HOUR / 2), start);
        expect(clock.minutes).toBe(parseTime("15:00"));
    });

    it("isClampedBeforeClosingTime", () => {
        const start = new Date(2026, 11, 4, 23, 30); // friday night: the demo runs into saturday
        const clock = resolveClock(new Date(start.getTime() + 9 * MS_PER_HOUR), start);
        expect(clock.minutes).toBe(parseTime("22:59"));
    });
});
