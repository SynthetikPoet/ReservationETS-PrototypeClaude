"use client";

/**
 * Responsibility: the app bar: name, live update status with refresh, demo badge, and the links to
 * alerts and reservations with their counts.
 * @module
 */

import { Bell, CalendarCheck, RefreshCw } from "lucide-react";
import Link from "next/link";

import { ThemeToggle } from "@/components/ui/ThemeToggle";
import { relevantAlerts, isAlertActive } from "@/domain/alerts";
import { CAMPUS } from "@/domain/campus";
import { isReservationPast } from "@/domain/reservation";
import { dayName, formatClock, formatElapsed } from "@/domain/time";
import { campusActions, useCampusSnapshot } from "@/state/useCampus";

const MS_PER_MINUTE = 60_000;

/**
 * Shows the app bar.
 * @returns The header.
 */
export function AppHeader() {
    const snapshot = useCampusSnapshot();
    const { clock, live } = snapshot;

    const activeAlertCount =
        clock === null ? null : CAMPUS.alerts.filter((alert) => isAlertActive(alert, clock)).length;
    const upcomingAlertCount = clock === null ? 0 : relevantAlerts(CAMPUS.alerts, clock).length;
    const reservationCount =
        clock === null
            ? null
            : snapshot.reservations.filter((reservation) => !isReservationPast(reservation, clock)).length;

    // shown on the simulated clock, so in demo mode it matches the demo time and not the real one
    const elapsedMs = live === null ? 0 : snapshot.nowMs - live.updatedAt;
    const updatedMinutes = clock === null ? 0 : clock.minutes - elapsedMs / MS_PER_MINUTE;

    return (
        <header className="app-bar sticky top-0 z-30 border-b-[1.5px] border-rule bg-ink text-paper">
            <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-2 gap-y-0 px-4 py-1 sm:px-6">
                <Link
                    href="/"
                    className="mr-auto flex min-h-11 items-center gap-2"
                    aria-label="ReservationETS, accueil"
                >
                    <span
                        aria-hidden="true"
                        className="flex size-8 items-center justify-center bg-brand font-display text-xl leading-none font-bold text-surface"
                    >
                        É
                    </span>
                    <span className="font-display text-2xl leading-none font-bold">
                        Reservation<span className="text-brand">ÉTS</span>
                    </span>
                </Link>

                <Link
                    href="/alertes"
                    className="relative inline-flex min-h-11 items-center gap-2 px-3 hover:bg-paper/15"
                    aria-label={
                        activeAlertCount === null
                            ? "Alertes"
                            : `Alertes : ${activeAlertCount} active(s), ${upcomingAlertCount} au total aujourd'hui`
                    }
                >
                    <Bell aria-hidden="true" className="size-5" />
                    <span className="hidden sm:inline">Alertes</span>
                    {activeAlertCount !== null && activeAlertCount > 0 && (
                        <span className="min-w-5 rounded-full bg-busy px-1.5 text-center text-xs font-semibold text-busy-text">
                            {activeAlertCount}
                        </span>
                    )}
                </Link>
                <Link
                    href="/reservations"
                    className="inline-flex min-h-11 items-center gap-2 px-3 hover:bg-paper/15"
                    aria-label={
                        reservationCount === null ? "Mes réservations" : `Mes réservations : ${reservationCount}`
                    }
                >
                    <CalendarCheck aria-hidden="true" className="size-5" />
                    <span className="hidden sm:inline">Mes réservations</span>
                    {reservationCount !== null && reservationCount > 0 && (
                        <span className="min-w-5 rounded-full bg-paper px-1.5 text-center text-xs font-semibold text-ink">
                            {reservationCount}
                        </span>
                    )}
                </Link>
            </div>

            <div className="border-t border-paper/20">
                <div
                    className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-3 gap-y-1 px-4 py-1 text-sm sm:px-6"
                    aria-live="polite"
                >
                    {live === null || clock === null ? (
                        <span>Chargement des données en direct…</span>
                    ) : (
                        <>
                            <span className="flex items-center gap-2">
                                <span aria-hidden="true" className="live-dot size-2 rounded-full bg-calm" />
                                Mis à jour à {formatClock(updatedMinutes)} ({formatElapsed(elapsedMs)})
                            </span>
                            <button
                                type="button"
                                onClick={() => campusActions().refresh()}
                                className="inline-flex min-h-11 items-center gap-1.5 px-2.5 font-medium hover:bg-paper/15"
                            >
                                <RefreshCw aria-hidden="true" className="size-4" />
                                Actualiser
                            </button>
                            {clock.isDemo && (
                                <span
                                    className="rounded-full bg-busy px-3 py-0.5 font-semibold text-busy-text"
                                    title="Le campus est fermé en ce moment : l'app simule une journée de semaine."
                                >
                                    Mode démo : {dayName(clock.day).toLowerCase()} {formatClock(clock.minutes)}
                                </span>
                            )}
                        </>
                    )}
                    <div className="ml-auto">
                        <ThemeToggle />
                    </div>
                </div>
            </div>
        </header>
    );
}
