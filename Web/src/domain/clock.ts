/**
 * Responsibility: turn the device's real time into the simulated clock of SPEC §2, switching to a
 * demo time outside service hours.
 * @module
 */

import { isoWeekday, MINUTES_PER_HOUR, parseTime, toDateKey } from "@/domain/time";
import type { SimClock } from "@/domain/types";

/** Service hours: outside them the campus is closed and the app shows the demo time instead. */
export const SERVICE_START = "07:00";
export const SERVICE_END = "23:00";
/** The demo shows a busy afternoon so every feature has something to show. */
export const DEMO_TIME = "14:30";

const LAST_WEEKDAY = 5;
const MS_PER_MINUTE = 60_000;

/**
 * Checks whether a real date falls on a weekday between SERVICE_START and SERVICE_END.
 * @param date The real date.
 * @returns True when the real clock can be used as is.
 */
export function isServiceTime(date: Date): boolean {
    const day = isoWeekday(date.getDay());
    const minutes = date.getHours() * MINUTES_PER_HOUR + date.getMinutes();
    return day <= LAST_WEEKDAY && minutes >= parseTime(SERVICE_START) && minutes < parseTime(SERVICE_END);
}

/**
 * Finds the demo date for a real date outside service hours: the next weekday at DEMO_TIME. Early in
 * the morning of a weekday, "next" is the same day, since that day's service has not started yet.
 * @param date The real date, outside service hours.
 * @returns A new date set to the demo day at DEMO_TIME.
 */
export function nextDemoDate(date: Date): Date {
    const demo = new Date(date.getTime());
    const minutes = date.getHours() * MINUTES_PER_HOUR + date.getMinutes();
    const isBeforeService = minutes < parseTime(SERVICE_START);
    if (!isBeforeService || isoWeekday(demo.getDay()) > LAST_WEEKDAY) {
        demo.setDate(demo.getDate() + 1);
    }
    while (isoWeekday(demo.getDay()) > LAST_WEEKDAY) {
        demo.setDate(demo.getDate() + 1);
    }

    const demoMinutes = parseTime(DEMO_TIME);
    demo.setHours(Math.floor(demoMinutes / MINUTES_PER_HOUR), demoMinutes % MINUTES_PER_HOUR, 0, 0);
    return demo;
}

/**
 * Builds the simulated clock. In demo mode the clock starts at DEMO_TIME when the session starts and
 * then moves with real time, so the live drift and countdowns keep moving; it never passes
 * SERVICE_END.
 * @param realNow The device's current time.
 * @param sessionStart When the app was opened; anchors the demo clock.
 * @returns The simulated clock.
 */
export function resolveClock(realNow: Date, sessionStart: Date): SimClock {
    if (isServiceTime(realNow)) {
        return {
            day: isoWeekday(realNow.getDay()),
            minutes: realNow.getHours() * MINUTES_PER_HOUR + realNow.getMinutes() + realNow.getSeconds() / 60,
            dateKey: toDateKey(realNow),
            isDemo: false,
        };
    }

    // if the session started during service hours, the demo starts now, not at the session start
    const anchor = isServiceTime(sessionStart) ? realNow : sessionStart;
    const demoStart = nextDemoDate(anchor);
    const elapsedMinutes = Math.max(0, (realNow.getTime() - anchor.getTime()) / MS_PER_MINUTE);
    const lastMinute = parseTime(SERVICE_END) - 1;
    return {
        day: isoWeekday(demoStart.getDay()),
        minutes: Math.min(parseTime(DEMO_TIME) + elapsedMinutes, lastMinute),
        dateKey: toDateKey(demoStart),
        isDemo: true,
    };
}
