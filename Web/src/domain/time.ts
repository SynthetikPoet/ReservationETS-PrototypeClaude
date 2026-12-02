/**
 * Responsibility: convert and format times of day, in the French style used by the UI ("14 h 30").
 * @module
 */

export const MINUTES_PER_HOUR = 60;
export const MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR;

const FRENCH_DAY_NAMES: readonly string[] = [
    "",
    "Lundi",
    "Mardi",
    "Mercredi",
    "Jeudi",
    "Vendredi",
    "Samedi",
    "Dimanche",
];

/**
 * Parses an "HH:mm" string into minutes since midnight.
 * @param text The time, e.g. "14:30".
 * @returns The number of minutes since midnight.
 * @throws Error when the text is not "HH:mm".
 */
export function parseTime(text: string): number {
    const match = /^(\d{1,2}):(\d{2})$/.exec(text);
    if (match === null) throw new Error("Invalid time format: " + text);

    return Number(match[1]) * MINUTES_PER_HOUR + Number(match[2]);
}

/**
 * Formats minutes since midnight as "14 h 30" (or "9 h 05").
 * @param minutes Minutes since midnight; fractions are dropped.
 * @returns The French time of day.
 */
export function formatClock(minutes: number): string {
    const whole = Math.floor(minutes);
    const hours = Math.floor(whole / MINUTES_PER_HOUR) % 24;
    const rest = whole % MINUTES_PER_HOUR;
    return `${hours} h ${String(rest).padStart(2, "0")}`;
}

/**
 * Formats a duration as "1 h 58", "2 h" or "45 min".
 * @param minutes The duration in minutes; fractions are dropped.
 * @returns The French duration.
 */
export function formatDuration(minutes: number): string {
    const whole = Math.max(0, Math.floor(minutes));
    const hours = Math.floor(whole / MINUTES_PER_HOUR);
    const rest = whole % MINUTES_PER_HOUR;
    if (hours === 0) return `${rest} min`;
    if (rest === 0) return `${hours} h`;

    return `${hours} h ${String(rest).padStart(2, "0")}`;
}

/**
 * Gets the French name of a weekday.
 * @param day 1 = Monday … 7 = Sunday.
 * @returns The day name, e.g. "Lundi".
 */
export function dayName(day: number): string {
    return FRENCH_DAY_NAMES[day] ?? "";
}

/**
 * Converts a JavaScript `Date.getDay()` value (0 = Sunday) to 1 = Monday … 7 = Sunday.
 * @param jsDay The value from `Date.getDay()`.
 * @returns The ISO weekday.
 */
export function isoWeekday(jsDay: number): number {
    return jsDay === 0 ? 7 : jsDay;
}

/**
 * Formats a date as "YYYY-MM-DD" in local time.
 * @param date The date.
 * @returns The date key.
 */
export function toDateKey(date: Date): string {
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const dayOfMonth = String(date.getDate()).padStart(2, "0");
    return `${date.getFullYear()}-${month}-${dayOfMonth}`;
}

/**
 * Formats a "YYYY-MM-DD" key as a long French date, e.g. "mardi 1 décembre 2026".
 * @param dateKey The date key.
 * @returns The French date.
 */
export function formatDateKey(dateKey: string): string {
    const [year, month, dayOfMonth] = dateKey.split("-").map(Number);
    const date = new Date(year, month - 1, dayOfMonth);
    return date.toLocaleDateString("fr-CA", { weekday: "long", day: "numeric", month: "long", year: "numeric" });
}

/**
 * Says how long ago something happened, e.g. "à l'instant" or "il y a 3 min".
 * @param elapsedMs The elapsed real time in milliseconds.
 * @returns The French relative time.
 */
export function formatElapsed(elapsedMs: number): string {
    const elapsedMinutes = Math.floor(elapsedMs / 60_000);
    if (elapsedMinutes < 1) return "à l'instant";

    return `il y a ${formatDuration(elapsedMinutes)}`;
}
