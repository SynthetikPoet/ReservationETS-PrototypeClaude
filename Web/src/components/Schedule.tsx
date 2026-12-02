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
 * Shows today's classes as a timetable: the hours in big condensed figures on the left, the class in
 * progress filled with ink, those already over faded.
 * @param props The room and the simulated clock.
 * @returns The list.
 */
export function TodaySchedule({ room, clock }: { room: Room; clock: SimClock }) {
    const entries = scheduleForDay(room, clock.day);
    if (entries.length === 0) {
        return (
            <p className="rounded-tile border-[1.5px] border-dashed border-rule px-4 py-3 text-ink-soft">
                Aucun cours dans cette salle aujourd&apos;hui.
            </p>
        );
    }

    return (
        <ol className="flex flex-col border-[1.5px] border-ink bg-surface">
            {entries.map((entry) => {
                const isOver = parseTime(entry.end) <= clock.minutes;
                const isNow = parseTime(entry.start) <= clock.minutes && !isOver;
                return (
                    <li
                        key={`${entry.start}-${entry.course}`}
                        className={`flex flex-wrap items-center gap-x-4 gap-y-1 border-b border-rule px-3 py-2.5 last:border-b-0 ${
                            isNow ? "bg-ink text-surface" : ""
                        } ${isOver ? "opacity-60" : ""}`}
                    >
                        <span className="w-40 font-display text-xl leading-tight font-semibold">{hours(entry)}</span>
                        <span className="font-semibold">{entry.course}</span>
                        <span className={isNow ? "opacity-80" : "text-ink-soft"}>
                            {entry.type}, {entry.enrolled} inscrits
                        </span>
                        {isNow && (
                            <span className="ml-auto rounded-full bg-surface px-2.5 text-sm font-semibold text-ink">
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
                        className={`rounded-tile bg-surface p-2 ${
                            isToday ? "border-2 border-route" : "border-[1.5px] border-rule"
                        }`}
                    >
                        <h3 className="mb-1.5 flex items-center justify-between gap-1 border-b border-rule pb-1 text-base font-semibold">
                            {dayName(day)}
                            {isToday && (
                                <span className="rounded-full border-[1.5px] border-route px-1.5 text-xs font-semibold">
                                    Aujourd&apos;hui
                                </span>
                            )}
                        </h3>
                        {entries.length === 0 ? (
                            <p className="text-sm text-ink-soft">Aucun cours</p>
                        ) : (
                            <ul className="flex flex-col gap-2">
                                {entries.map((entry) => (
                                    <li key={`${entry.start}-${entry.course}`} className="text-sm">
                                        <span className="block font-display text-lg leading-tight font-semibold">
                                            {hours(entry)}
                                        </span>
                                        <span className="text-ink-soft">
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
