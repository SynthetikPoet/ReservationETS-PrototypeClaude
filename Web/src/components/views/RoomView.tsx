"use client";

/**
 * Responsibility: the room screen: live state, how long it stays free, capacity, noise, outlets,
 * features, today's and the week's classes, and the two separate actions Itinéraire and Réserver.
 * @module
 */

import { CalendarPlus, Clock, Hourglass, Info, Navigation } from "lucide-react";
import Link from "next/link";

import { Breadcrumbs } from "@/components/Breadcrumbs";
import { placeCrumbs, roomHref } from "@/components/crumbs";
import { FavoriteButton } from "@/components/FavoriteButton";
import { RoomStatePill, unavailableSentence } from "@/components/roomDisplay";
import { WeekSchedule, TodaySchedule } from "@/components/Schedule";
import { computeRoomStatus, FREE_UNTIL_CAUSE_LABELS, UNAVAILABLE_LABELS, type RoomStatus } from "@/domain/availability";
import { CAMPUS, findBuilding, findFloor, findRoom } from "@/domain/campus";
import { NOISE_EXPLANATION, NOISE_LABELS } from "@/domain/noise";
import { formatClock, formatDuration } from "@/domain/time";
import { useCampusState } from "@/state/useCampus";

/**
 * Shows the "free until" panel, the answer to "can I stay?" (users 1 and 4).
 * @param props The room's status.
 * @returns The panel.
 */
function AvailabilityPanel({ status }: { status: RoomStatus }) {
    if (
        !status.isAvailable ||
        status.freeUntil === null ||
        status.minutesLeft === null ||
        status.freeUntilCause === null
    ) {
        return (
            <div className="rounded-2xl border border-line bg-surface p-4">
                <p className="text-2xl font-extrabold">
                    {status.unavailableReason === null ? "Indisponible" : UNAVAILABLE_LABELS[status.unavailableReason]}
                </p>
                <p className="mt-1 text-muted">{unavailableSentence(status)}</p>
            </div>
        );
    }

    return (
        <div
            className={`rounded-2xl border p-4 ${status.isShortStay ? "border-moderate-mark bg-moderate-soft" : "border-calm/40 bg-calm-soft"}`}
        >
            <p className="flex items-center gap-2 text-2xl font-extrabold">
                <Clock aria-hidden="true" className="size-6 shrink-0" />
                Libre jusqu&apos;à {formatClock(status.freeUntil)}
            </p>
            <p className="mt-1">
                Encore <strong>{formatDuration(status.minutesLeft)}</strong> : ensuite,{" "}
                {FREE_UNTIL_CAUSE_LABELS[status.freeUntilCause]}.
            </p>
            {status.isShortStay && (
                <p className="mt-2 flex items-start gap-2 font-semibold text-ink" role="note">
                    <Hourglass aria-hidden="true" className="mt-0.5 size-5 shrink-0 text-moderate" />
                    Moins de {CAMPUS.rules.shortStayWarningMinutes} min :{" "}
                    {FREE_UNTIL_CAUSE_LABELS[status.freeUntilCause]} bientôt.
                </p>
            )}
        </div>
    );
}

/**
 * Shows one figure of the room.
 * @param props The label, the value and an optional note.
 * @returns The entry of the definition list.
 */
function Fact({ label, value, note = null }: { label: string; value: string; note?: string | null }) {
    return (
        <div className="rounded-xl border border-line bg-surface p-3">
            <dt className="text-sm text-muted">{label}</dt>
            <dd className="text-2xl leading-tight font-extrabold [font-stretch:85%]">{value}</dd>
            {note !== null && <dd className="mt-1 text-sm text-muted">{note}</dd>}
        </div>
    );
}

/**
 * Shows a room.
 * @param props The room id (already checked by the page).
 * @returns The page content.
 */
export function RoomView({ roomId }: { roomId: string }) {
    const room = findRoom(CAMPUS, roomId);
    const building = room === null ? null : findBuilding(CAMPUS, room.buildingId);
    const floor = building === null || room === null ? null : findFloor(building, room.floor);
    const state = useCampusState();
    const status = state === null || room === null ? null : computeRoomStatus(state, room);

    if (room === null || building === null || floor === null) return null;

    return (
        <div className="flex flex-col gap-5">
            <Breadcrumbs items={placeCrumbs(building, floor, room, null)} />

            <header className="flex flex-col gap-4 sm:flex-row sm:items-center">
                <h1 className="flex items-stretch self-start overflow-hidden rounded-xl bg-ink text-white">
                    <span className="sr-only">Salle {room.id}</span>
                    <span
                        aria-hidden="true"
                        className="flex items-center bg-white/10 px-3 text-3xl font-black [font-stretch:75%]"
                    >
                        {building.shortName}
                    </span>
                    <span aria-hidden="true" className="px-4 py-2 text-5xl leading-none font-black [font-stretch:75%]">
                        {room.number}
                    </span>
                </h1>
                <div className="flex-1">
                    <p className="text-lg font-bold">{room.kindLabel}</p>
                    <p className="text-muted">
                        {building.name}, {floor.label}
                    </p>
                    <div className="mt-2 flex flex-wrap items-center gap-2">
                        {status !== null && <RoomStatePill status={status} />}
                        <FavoriteButton roomId={room.id} />
                    </div>
                </div>
            </header>

            {status === null ? (
                <div className="h-28 animate-pulse rounded-2xl bg-surface" />
            ) : (
                <AvailabilityPanel status={status} />
            )}

            <section aria-label="Actions" className="grid gap-2 sm:grid-cols-2">
                <Link
                    href={`${roomHref(room)}/itineraire`}
                    className="flex min-h-14 items-center justify-center gap-2 rounded-xl border-2 border-ink bg-surface px-4 text-lg font-bold hover:border-action hover:text-action"
                >
                    <Navigation aria-hidden="true" className="size-5" />
                    Itinéraire
                    <span className="text-sm font-normal text-muted">(voir le chemin)</span>
                </Link>
                {room.reservable ? (
                    <Link
                        href={`${roomHref(room)}/reserver`}
                        className="flex min-h-14 items-center justify-center gap-2 rounded-xl bg-action px-4 text-lg font-bold text-white hover:bg-action-strong"
                    >
                        <CalendarPlus aria-hidden="true" className="size-5" />
                        Réserver
                        <span className="text-sm font-normal text-white/80">(bloquer un créneau)</span>
                    </Link>
                ) : (
                    <p className="flex min-h-14 items-center gap-2 rounded-xl border border-dashed border-line px-4 text-muted">
                        <Info aria-hidden="true" className="size-5 shrink-0" />
                        Pas de réservation pour cette salle : premier arrivé, premier servi.
                    </p>
                )}
            </section>

            <section aria-labelledby="facts-title">
                <h2 id="facts-title" className="sr-only">
                    En ce moment
                </h2>
                <dl className="grid grid-cols-2 gap-2 md:grid-cols-4">
                    <Fact
                        label="Capacité"
                        value={`${room.capacityMin}–${room.capacityMax} pers.`}
                        note="minimum et maximum"
                    />
                    <Fact
                        label="Présentes maintenant"
                        value={status === null ? "…" : String(status.occupants)}
                        note={
                            status !== null && status.classInProgress !== null
                                ? "inscrits au cours"
                                : "mesure en direct"
                        }
                    />
                    <Fact label="Places libres" value={status === null ? "…" : String(status.freeSeats)} />
                    <Fact label="Prises libres" value={`${room.outletsFree} / ${room.outlets}`} />
                </dl>
                <div className="mt-2 rounded-xl border border-line bg-surface p-3">
                    <p className="text-sm text-muted">Niveau sonore</p>
                    <p className="text-2xl font-extrabold [font-stretch:85%]">
                        {status === null ? "…" : `${NOISE_LABELS[status.noiseLevel]} (${status.noiseDb} dB)`}
                    </p>
                    <p className="mt-1 text-sm text-muted">{NOISE_EXPLANATION}</p>
                </div>
            </section>

            {room.features.length > 0 && (
                <section aria-labelledby="features-title" className="flex flex-col gap-2">
                    <h2 id="features-title" className="text-xl font-bold">
                        Équipements
                    </h2>
                    <ul className="flex flex-wrap gap-2">
                        {room.features.map((feature) => (
                            <li
                                key={feature}
                                className="rounded-full border border-line bg-surface px-3 py-1.5 text-sm"
                            >
                                {feature}
                            </li>
                        ))}
                    </ul>
                </section>
            )}

            <section aria-labelledby="today-title" className="flex flex-col gap-2">
                <h2 id="today-title" className="text-xl font-bold">
                    Aujourd&apos;hui
                </h2>
                {state === null ? (
                    <div className="h-16 animate-pulse rounded-xl bg-surface" />
                ) : (
                    <TodaySchedule room={room} clock={state.clock} />
                )}
            </section>

            <section aria-labelledby="week-title" className="flex flex-col gap-2">
                <h2 id="week-title" className="text-xl font-bold">
                    Cours de la semaine
                </h2>
                <WeekSchedule room={room} today={state?.clock.day ?? null} />
            </section>
        </div>
    );
}
