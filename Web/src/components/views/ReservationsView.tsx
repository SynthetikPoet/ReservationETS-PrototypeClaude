"use client";

/**
 * Responsibility: "Mes réservations": the user's bookings, upcoming first, each with a cancel action.
 * @module
 */

import { CalendarX, Trash2 } from "lucide-react";
import Link from "next/link";
import { useState } from "react";

import { Breadcrumbs } from "@/components/Breadcrumbs";
import { CAMPUS, findBuilding, findRoom } from "@/domain/campus";
import { isReservationOngoing, isReservationPast, type Reservation } from "@/domain/reservation";
import { formatClock, formatDateKey, formatDuration } from "@/domain/time";
import type { SimClock } from "@/domain/types";
import { campusActions, useCampusSnapshot } from "@/state/useCampus";

/**
 * Sorts bookings by date, then start time.
 * @param first A booking.
 * @param second Another booking.
 * @returns The sort order.
 */
function byDateAndStart(first: Reservation, second: Reservation): number {
    if (first.dateKey !== second.dateKey) return first.dateKey < second.dateKey ? -1 : 1;

    return first.start - second.start;
}

/**
 * Shows one booking. Cancelling asks for a second tap, so a slip of the finger does not lose it.
 * @param props The booking, the clock and whether it is over.
 * @returns The list item.
 */
function ReservationItem({
    reservation,
    clock,
    isPast,
}: {
    reservation: Reservation;
    clock: SimClock;
    isPast: boolean;
}) {
    const [isConfirming, setIsConfirming] = useState<boolean>(false);
    const room = findRoom(CAMPUS, reservation.roomId);
    const building = room === null ? null : findBuilding(CAMPUS, room.buildingId);
    const isOngoing = isReservationOngoing(reservation, clock);

    return (
        <li
            className={`rounded-tile border-[1.5px] border-ink border-l-[6px] bg-surface p-4 ${
                isOngoing ? "border-l-calm" : isPast ? "border-l-rule" : "border-l-route"
            } ${isPast ? "opacity-70" : ""}`}
        >
            <div className="flex flex-wrap items-start justify-between gap-2">
                <p className="font-display text-[44px] leading-none font-bold">
                    {room === null ? (
                        reservation.roomId
                    ) : (
                        <Link href={`/salle/${room.id}`} className="underline-offset-4 hover:underline">
                            {room.id}
                        </Link>
                    )}
                </p>
                <span
                    className={`rounded-full border-[1.5px] px-2.5 py-0.5 text-sm font-semibold ${
                        isOngoing
                            ? "border-calm bg-calm/15"
                            : isPast
                              ? "border-ink-soft bg-rule/40"
                              : "border-route bg-route/10"
                    }`}
                >
                    {isOngoing ? "En cours" : isPast ? "Terminée" : "À venir"}
                </span>
            </div>
            {building !== null && <p className="text-ink-soft">{building.name}</p>}
            <p className="mt-2 font-display text-[28px] leading-none font-semibold">
                {formatClock(reservation.start)} – {formatClock(reservation.end)}
            </p>
            <p className="mt-1 first-letter:uppercase">{formatDateKey(reservation.dateKey)}</p>
            <p className="text-ink-soft">
                {formatDuration(reservation.end - reservation.start)}, {reservation.people}{" "}
                {reservation.people > 1 ? "personnes" : "personne"}
            </p>
            <p className="mt-2 border-t border-dashed border-ink-soft pt-2 text-sm text-ink-soft">
                Numéro <span className="font-display text-xl font-bold tracking-wide text-ink">{reservation.id}</span>
            </p>

            <div className="mt-3 flex flex-wrap items-center gap-2">
                {!isConfirming ? (
                    <button
                        type="button"
                        onClick={() => setIsConfirming(true)}
                        className="inline-flex min-h-11 items-center gap-2 rounded-tile border-[1.5px] border-ink px-3 font-medium hover:bg-full/15"
                    >
                        <Trash2 aria-hidden="true" className="size-4" />
                        {isPast ? "Retirer de la liste" : "Annuler la réservation"}
                    </button>
                ) : (
                    <>
                        <span className="font-semibold">Annuler {reservation.id} ?</span>
                        <button
                            type="button"
                            onClick={() => campusActions().cancelReservation(reservation.id)}
                            className="min-h-11 rounded-tile border-[1.5px] border-ink bg-full px-4 font-semibold text-paper"
                        >
                            Oui, annuler
                        </button>
                        <button
                            type="button"
                            onClick={() => setIsConfirming(false)}
                            className="min-h-11 rounded-tile border-[1.5px] border-ink px-4 font-medium hover:bg-route-soft"
                        >
                            Non, garder
                        </button>
                    </>
                )}
            </div>
        </li>
    );
}

/**
 * Shows the user's bookings.
 * @returns The page content.
 */
export function ReservationsView() {
    const snapshot = useCampusSnapshot();
    const clock = snapshot.clock;
    const sorted = [...snapshot.reservations].sort(byDateAndStart);
    const upcoming = clock === null ? [] : sorted.filter((reservation) => !isReservationPast(reservation, clock));
    const past = clock === null ? [] : sorted.filter((reservation) => isReservationPast(reservation, clock));

    return (
        <div className="flex flex-col gap-6">
            <Breadcrumbs
                items={[
                    { label: "Accueil", href: "/" },
                    { label: "Mes réservations", href: null },
                ]}
            />
            <h1 className="text-[28px] font-bold sm:text-[44px]">Mes réservations</h1>

            {clock === null && <div className="h-32 animate-pulse rounded-tile bg-rule" />}

            {clock !== null && sorted.length === 0 && (
                <div className="flex flex-col items-start gap-3 rounded-tile border-[1.5px] border-dashed border-ink-soft p-5">
                    <CalendarX aria-hidden="true" className="size-8 text-ink-soft" />
                    <p className="text-lg font-semibold">Aucune réservation pour l&apos;instant.</p>
                    <p className="text-ink-soft">
                        Choisissez une salle réservable depuis l&apos;accueil, puis touchez « Réserver ».
                    </p>
                    <Link
                        href="/"
                        className="inline-flex min-h-11 items-center rounded-tile bg-brand px-4 font-semibold text-paper hover:opacity-90"
                    >
                        Trouver une salle
                    </Link>
                </div>
            )}

            {clock !== null && upcoming.length > 0 && (
                <section aria-labelledby="upcoming-title" className="flex flex-col gap-2">
                    <h2 id="upcoming-title" className="text-[28px] font-bold">
                        À venir et en cours
                    </h2>
                    <ul className="grid gap-3 md:grid-cols-2">
                        {upcoming.map((reservation) => (
                            <ReservationItem
                                key={reservation.id}
                                reservation={reservation}
                                clock={clock}
                                isPast={false}
                            />
                        ))}
                    </ul>
                </section>
            )}

            {clock !== null && past.length > 0 && (
                <section aria-labelledby="past-title" className="flex flex-col gap-2">
                    <h2 id="past-title" className="text-[28px] font-bold">
                        Terminées
                    </h2>
                    <ul className="grid gap-3 md:grid-cols-2">
                        {past.map((reservation) => (
                            <ReservationItem key={reservation.id} reservation={reservation} clock={clock} isPast />
                        ))}
                    </ul>
                </section>
            )}
        </div>
    );
}
