"use client";

/**
 * Responsibility: the room screen: live state, how long it stays free, capacity, noise, outlets,
 * features, today's and the week's classes, and the two separate actions Itinéraire and Réserver.
 * @module
 */

import { CalendarPlus, Hourglass, Info, Navigation } from "lucide-react";
import Link from "next/link";
import type { ReactNode } from "react";

import { Breadcrumbs } from "@/components/Breadcrumbs";
import { placeCrumbs, roomHref } from "@/components/crumbs";
import { FavoriteButton } from "@/components/FavoriteButton";
import { SeatMeter } from "@/components/ui/SeatMeter";
import { RoomStatePill, unavailableSentence } from "@/components/roomDisplay";
import { WeekSchedule, TodaySchedule } from "@/components/Schedule";
import { computeRoomStatus, FREE_UNTIL_CAUSE_LABELS, UNAVAILABLE_LABELS, type RoomStatus } from "@/domain/availability";
import { CAMPUS, findBuilding, findFloor, findRoom } from "@/domain/campus";
import { crowdingLevel } from "@/domain/crowding";
import { NOISE_EXPLANATION, NOISE_LABELS } from "@/domain/noise";
import { formatClock, formatDuration } from "@/domain/time";
import { useCampusState } from "@/state/useCampus";

/**
 * Shows the "free until" panel, the answer to "can I stay?" (users 1 and 4). The time is the biggest
 * figure of the screen; the left edge carries the color (green, or yellow for a short stay).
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
            <div className="rounded-tile border-[1.5px] border-ink border-l-[6px] border-l-ink-soft bg-surface p-4">
                <p className="font-display text-[44px] leading-none font-bold">
                    {status.unavailableReason === null ? "Indisponible" : UNAVAILABLE_LABELS[status.unavailableReason]}
                </p>
                <p className="mt-2 text-ink-soft">{unavailableSentence(status)}</p>
            </div>
        );
    }

    return (
        <div
            className={`rounded-tile border-[1.5px] border-ink border-l-[6px] bg-surface p-4 ${status.isShortStay ? "border-l-busy" : "border-l-calm"}`}
        >
            <p className="font-display text-[28px] leading-none font-semibold">
                Libre jusqu&apos;à
                <span className="ml-3 text-[44px] leading-none font-bold sm:text-[72px]">
                    {formatClock(status.freeUntil)}
                </span>
            </p>
            <p className="mt-2">
                Encore <strong>{formatDuration(status.minutesLeft)}</strong> : ensuite,{" "}
                {FREE_UNTIL_CAUSE_LABELS[status.freeUntilCause]}.
            </p>
            {status.isShortStay && (
                <p
                    className="mt-3 flex items-start gap-2 rounded-tile border-[1.5px] border-busy bg-busy/20 p-2 font-semibold text-ink"
                    role="note"
                >
                    <Hourglass aria-hidden="true" className="mt-0.5 size-5 shrink-0" />
                    Moins de {CAMPUS.rules.shortStayWarningMinutes} min :{" "}
                    {FREE_UNTIL_CAUSE_LABELS[status.freeUntilCause]} bientôt.
                </p>
            )}
        </div>
    );
}

/**
 * Shows one figure of the room, in big condensed digits.
 * @param props The label, the value, an optional note and an optional extra (a meter).
 * @returns The entry of the definition list.
 */
function Fact({
    label,
    value,
    note = null,
    extra = null,
}: {
    label: string;
    value: string;
    note?: string | null;
    extra?: ReactNode;
}) {
    return (
        <div className="flex flex-col gap-1 rounded-tile border-[1.5px] border-ink bg-surface p-3">
            <dt className="text-sm text-ink-soft">{label}</dt>
            <dd className="font-display text-[44px] leading-none font-bold">{value}</dd>
            {extra !== null && <dd>{extra}</dd>}
            {note !== null && <dd className="text-sm text-ink-soft">{note}</dd>}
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

    const occupancy = status === null ? 0 : Math.min(1, status.occupants / room.capacityMax);

    return (
        <div className="flex flex-col gap-6">
            <Breadcrumbs items={placeCrumbs(building, floor, room, null)} />

            <header className="flex flex-col gap-4 sm:flex-row sm:items-center">
                <h1 className="flex items-baseline gap-1 self-start rounded-tile border-[1.5px] border-ink bg-surface px-4 py-2 leading-none">
                    <span className="sr-only">Salle {room.id}</span>
                    <span aria-hidden="true" className="font-display text-[44px] font-bold text-ink-soft">
                        {building.shortName}
                    </span>
                    <span aria-hidden="true" className="font-display text-[72px] leading-none font-bold">
                        {room.number}
                    </span>
                </h1>
                <div className="flex-1">
                    <p className="text-xl font-semibold">{room.kindLabel}</p>
                    <p className="text-ink-soft">
                        {building.name}, {floor.label}
                    </p>
                    <div className="mt-2 flex flex-wrap items-center gap-2">
                        {status !== null && <RoomStatePill status={status} />}
                        <FavoriteButton roomId={room.id} />
                    </div>
                </div>
            </header>

            {status === null ? (
                <div className="h-28 animate-pulse rounded-tile bg-rule" />
            ) : (
                <AvailabilityPanel status={status} />
            )}

            <section aria-label="Actions" className="grid gap-2 sm:grid-cols-2">
                <Link
                    href={`${roomHref(room)}/itineraire`}
                    className="flex min-h-14 flex-wrap items-center justify-center gap-x-2 rounded-tile border-[1.5px] border-ink bg-surface px-4 py-2 text-lg font-semibold hover:bg-route-soft"
                >
                    <Navigation aria-hidden="true" className="size-5 text-route" />
                    Itinéraire
                    <span className="text-sm font-normal text-ink-soft">(voir le chemin)</span>
                </Link>
                {room.reservable ? (
                    <Link
                        href={`${roomHref(room)}/reserver`}
                        className="flex min-h-14 flex-wrap items-center justify-center gap-x-2 rounded-tile border-[1.5px] border-brand bg-brand px-4 py-2 text-lg font-semibold text-paper hover:opacity-90"
                    >
                        <CalendarPlus aria-hidden="true" className="size-5" />
                        Réserver
                        <span className="text-sm font-normal opacity-90">(bloquer un créneau)</span>
                    </Link>
                ) : (
                    <p className="flex min-h-14 items-center gap-2 rounded-tile border-[1.5px] border-dashed border-ink-soft px-4 py-2 text-ink-soft">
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
                        value={`${room.capacityMin}–${room.capacityMax}`}
                        note="personnes, minimum et maximum"
                    />
                    <Fact
                        label="Présentes maintenant"
                        value={status === null ? "…" : String(status.occupants)}
                        extra={
                            status === null ? null : (
                                <SeatMeter
                                    ratio={occupancy}
                                    level={crowdingLevel(CAMPUS.rules, occupancy)}
                                    size="sm"
                                    label={`Salle occupée à ${Math.round(occupancy * 100)} %`}
                                />
                            )
                        }
                        note={
                            status !== null && status.classInProgress !== null
                                ? "inscrits au cours"
                                : "mesure en direct"
                        }
                    />
                    <Fact label="Places libres" value={status === null ? "…" : String(status.freeSeats)} />
                    <Fact label="Prises libres" value={`${room.outletsFree} / ${room.outlets}`} />
                </dl>
                <div className="mt-2 rounded-tile border-[1.5px] border-ink bg-surface p-3">
                    <p className="text-sm text-ink-soft">Niveau sonore</p>
                    <p className="font-display text-[28px] leading-tight font-bold">
                        {status === null ? "…" : `${NOISE_LABELS[status.noiseLevel]} (${status.noiseDb} dB)`}
                    </p>
                    <p className="mt-1 text-sm text-ink-soft">{NOISE_EXPLANATION}</p>
                </div>
            </section>

            {room.features.length > 0 && (
                <section aria-labelledby="features-title" className="flex flex-col gap-2">
                    <h2 id="features-title" className="text-[28px] font-bold">
                        Équipements
                    </h2>
                    <ul className="flex flex-wrap gap-2">
                        {room.features.map((feature) => (
                            <li
                                key={feature}
                                className="rounded-full border-[1.5px] border-rule bg-surface px-3 py-1.5 text-sm"
                            >
                                {feature}
                            </li>
                        ))}
                    </ul>
                </section>
            )}

            <section aria-labelledby="today-title" className="flex flex-col gap-2">
                <h2 id="today-title" className="text-[28px] font-bold">
                    Aujourd&apos;hui
                </h2>
                {state === null ? (
                    <div className="h-16 animate-pulse rounded-tile bg-rule" />
                ) : (
                    <TodaySchedule room={room} clock={state.clock} />
                )}
            </section>

            <section aria-labelledby="week-title" className="flex flex-col gap-2">
                <h2 id="week-title" className="text-[28px] font-bold">
                    Cours de la semaine
                </h2>
                <WeekSchedule room={room} today={state?.clock.day ?? null} />
            </section>
        </div>
    );
}
