/**
 * Responsibility: show a room's classes for today (with a "now" marker) and for the week (user 3).
 * @module
 */

import { scheduleForDay } from "@/domain/availability";
import { dayName, formatClock, parseTime } from "@/domain/time";
import type { Room, ScheduleEntry, SimClock } from "@/domain/types";

const WEEKDAYS: readonly number[] = [1, 2, 3, 4, 5];

/**
 * Formats a class's hours, e.g. "14 h 30 – 16 h 00".
 * @param entry The class.
 * @returns The hours.
 */
function hours(entry: ScheduleEntry): string {
    return `${formatClock(parseTime(entry.start))} – ${formatClock(parseTime(entry.end))}`;
}

/**
 * Shows today's classes, marking the one in progress and those already over.
 * @param props The room and the simulated clock.
 * @returns The list.
 */
export function TodaySchedule({ room, clock }: { room: Room; clock: SimClock }) {
    const entries = scheduleForDay(room, clock.day);
    if (entries.length === 0) {
        return (
            <p className="rounded-xl border border-dashed border-line px-4 py-3 text-muted">
                Aucun cours dans cette salle aujourd&apos;hui.
            </p>
        );
    }

    return (
        <ol className="flex flex-col gap-1.5">
            {entries.map((entry) => {
                const isOver = parseTime(entry.end) <= clock.minutes;
                const isNow = parseTime(entry.start) <= clock.minutes && !isOver;
                return (
                    <li
                        key={`${entry.start}-${entry.course}`}
                        className={`flex flex-wrap items-center gap-x-3 gap-y-1 rounded-xl border px-3 py-2 ${
                            isNow ? "border-ink bg-ink text-white" : "border-line bg-surface"
                        } ${isOver ? "opacity-60" : ""}`}
                    >
                        <span className="w-36 font-bold [font-stretch:85%]">{hours(entry)}</span>
                        <span className="font-semibold">{entry.course}</span>
                        <span className={isNow ? "text-white/80" : "text-muted"}>
                            {entry.type}, {entry.enrolled} inscrits
                        </span>
                        {isNow && (
                            <span className="ml-auto rounded-full bg-white px-2 text-sm font-bold text-ink">
                                En cours
                            </span>
                        )}
                        {isOver && <span className="ml-auto text-sm">Terminé</span>}
                    </li>
                );
            })}
        </ol>
    );
}

/**
 * Shows the week, one column per weekday on wide screens and one block per day on a phone.
 * @param props The room and today's weekday (null while the clock loads).
 * @returns The week grid.
 */
export function WeekSchedule({ room, today }: { room: Room; today: number | null }) {
    return (
        <div className="grid gap-2 sm:grid-cols-5">
            {WEEKDAYS.map((day) => {
                const entries = scheduleForDay(room, day);
                const isToday = day === today;
                return (
                    <section
                        key={day}
                        aria-label={dayName(day) + (isToday ? " (aujourd'hui)" : "")}
                        className={`rounded-xl border bg-surface p-2 ${isToday ? "border-action" : "border-line"}`}
                    >
                        <h3 className="mb-1 flex items-center justify-between text-sm font-bold">
                            {dayName(day)}
                            {isToday && (
                                <span className="rounded bg-action px-1.5 text-xs font-semibold text-white">
                                    Aujourd&apos;hui
                                </span>
                            )}
                        </h3>
                        {entries.length === 0 ? (
                            <p className="text-sm text-muted">Aucun cours</p>
                        ) : (
                            <ul className="flex flex-col gap-1">
                                {entries.map((entry) => (
                                    <li
                                        key={`${entry.start}-${entry.course}`}
                                        className="rounded-md bg-paper px-2 py-1 text-sm"
                                    >
                                        <span className="block font-semibold [font-stretch:85%]">{hours(entry)}</span>
                                        <span className="text-muted">
                                            {entry.course}, {entry.type.toLowerCase()}
                                        </span>
                                    </li>
                                ))}
                            </ul>
                        )}
                    </section>
                );
            })}
        </div>
    );
}
