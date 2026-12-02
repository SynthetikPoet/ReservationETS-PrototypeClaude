"use client";

/**
 * Responsibility: the booking simulation: pick a start, a duration and a group size, check for an
 * overlapping booking, then show a clear confirmation (user 4).
 * @module
 */

import { CalendarCheck, CircleCheck, Info, Navigation, TriangleAlert } from "lucide-react";
import Link from "next/link";
import { useState } from "react";

import { Breadcrumbs } from "@/components/Breadcrumbs";
import { placeCrumbs, roomHref } from "@/components/crumbs";
import { unavailableSentence } from "@/components/roomDisplay";
import { computeRoomStatus } from "@/domain/availability";
import { CAMPUS, findBuilding, findFloor, findRoom } from "@/domain/campus";
import { durationOptions, findOverlap, peopleOptions, startSlotOptions, type Reservation } from "@/domain/reservation";
import { formatClock, formatDateKey, formatDuration } from "@/domain/time";
import type { Room } from "@/domain/types";
import { campusActions, useCampusSnapshot, useCampusState } from "@/state/useCampus";

/** The "now" choice is kept as a word so it follows the clock instead of freezing at the minute it was picked. */
type StartChoice = "now" | number;

/**
 * Shows one radio option as a large chip.
 * @param props The group name, the label, whether it is checked and the change handler.
 * @returns The labelled radio.
 */
function ChoiceChip({
    name,
    label,
    isChecked,
    onSelect,
}: {
    name: string;
    label: string;
    isChecked: boolean;
    onSelect: () => void;
}) {
    return (
        <label
            className={`inline-flex min-h-11 cursor-pointer items-center rounded-lg border px-3 font-medium has-[:focus-visible]:outline-3 has-[:focus-visible]:outline-action ${
                isChecked ? "border-action bg-action text-white" : "border-line bg-surface hover:border-action"
            }`}
        >
            <input type="radio" name={name} checked={isChecked} onChange={onSelect} className="sr-only" />
            {label}
        </label>
    );
}

/**
 * Shows the confirmation ticket after a successful booking.
 * @param props The booking and its room.
 * @returns The confirmation.
 */
function Confirmation({ reservation, room }: { reservation: Reservation; room: Room }) {
    const building = findBuilding(CAMPUS, room.buildingId);
    return (
        <section aria-labelledby="confirm-title" className="flex flex-col gap-4">
            <div role="status" className="flex items-center gap-2 text-calm">
                <CircleCheck aria-hidden="true" className="size-7" />
                <h1 id="confirm-title" className="text-3xl font-extrabold tracking-tight text-ink">
                    Réservation confirmée
                </h1>
            </div>
            <div className="overflow-hidden rounded-2xl border-2 border-ink bg-surface">
                <div className="bg-ink px-4 py-3 text-white">
                    <p className="text-sm text-white/75">Numéro de réservation</p>
                    <p className="text-4xl font-black tracking-wide [font-stretch:75%]">{reservation.id}</p>
                </div>
                <dl className="grid gap-3 p-4 sm:grid-cols-2">
                    <div>
                        <dt className="text-sm text-muted">Salle</dt>
                        <dd className="text-lg font-bold">
                            {room.id}, {building?.name}
                        </dd>
                    </div>
                    <div>
                        <dt className="text-sm text-muted">Date</dt>
                        <dd className="text-lg font-bold first-letter:uppercase">
                            {formatDateKey(reservation.dateKey)}
                        </dd>
                    </div>
                    <div>
                        <dt className="text-sm text-muted">Heure</dt>
                        <dd className="text-lg font-bold">
                            {formatClock(reservation.start)} – {formatClock(reservation.end)} (
                            {formatDuration(reservation.end - reservation.start)})
                        </dd>
                    </div>
                    <div>
                        <dt className="text-sm text-muted">Personnes</dt>
                        <dd className="text-lg font-bold">{reservation.people}</dd>
                    </div>
                </dl>
                <p className="flex items-start gap-2 border-t border-line px-4 py-3 text-sm text-muted">
                    <Info aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
                    Rappel : une réservation dure au plus {formatDuration(CAMPUS.rules.reservation.maxMinutes)}. Notez
                    votre numéro ; vous pourrez annuler dans « Mes réservations ».
                </p>
            </div>
            <div className="flex flex-wrap gap-2">
                <Link
                    href={`${roomHref(room)}/itineraire`}
                    className="inline-flex min-h-12 items-center gap-2 rounded-xl bg-action px-5 font-bold text-white hover:bg-action-strong"
                >
                    <Navigation aria-hidden="true" className="size-5" />
                    Itinéraire vers la salle
                </Link>
                <Link
                    href="/reservations"
                    className="inline-flex min-h-12 items-center gap-2 rounded-xl border border-line bg-surface px-5 font-bold hover:border-action"
                >
                    <CalendarCheck aria-hidden="true" className="size-5" />
                    Mes réservations
                </Link>
            </div>
        </section>
    );
}

/**
 * Shows the booking form for a room.
 * @param props The room id (already checked by the page).
 * @returns The page content.
 */
export function ReserveView({ roomId }: { roomId: string }) {
    const room = findRoom(CAMPUS, roomId);
    const building = room === null ? null : findBuilding(CAMPUS, room.buildingId);
    const floor = building === null || room === null ? null : findFloor(building, room.floor);
    const state = useCampusState();
    const snapshot = useCampusSnapshot();
    const rules = CAMPUS.rules;

    const [startChoice, setStartChoice] = useState<StartChoice>("now");
    const [duration, setDuration] = useState<number>(rules.reservation.minMinutes * 2);
    const [people, setPeople] = useState<number>(
        room === null ? 1 : Math.min(room.capacityMax, Math.max(room.capacityMin, rules.defaultTeamSize)),
    );
    const [confirmed, setConfirmed] = useState<Reservation | null>(null);

    const status = state === null || room === null ? null : computeRoomStatus(state, room);

    if (room === null || building === null || floor === null) return null;

    const crumbs = placeCrumbs(building, floor, room, "Réserver");
    if (confirmed !== null) {
        return (
            <div className="flex flex-col gap-5">
                <Breadcrumbs items={crumbs} />
                <Confirmation reservation={confirmed} room={room} />
            </div>
        );
    }

    if (!room.reservable) {
        return (
            <div className="flex flex-col gap-5">
                <Breadcrumbs items={crumbs} />
                <h1 className="text-3xl font-extrabold tracking-tight">Premier arrivé, premier servi</h1>
                <p className="max-w-prose text-muted">
                    La salle {room.id} ({room.kindLabel.toLowerCase()}) ne se réserve pas : les places sont à qui arrive
                    en premier. L&apos;itinéraire vous y mène.
                </p>
                <Link
                    href={`${roomHref(room)}/itineraire`}
                    className="inline-flex min-h-12 items-center gap-2 self-start rounded-xl bg-action px-5 font-bold text-white hover:bg-action-strong"
                >
                    <Navigation aria-hidden="true" className="size-5" />
                    Itinéraire
                </Link>
            </div>
        );
    }

    if (state === null || status === null) {
        return (
            <div className="flex flex-col gap-5">
                <Breadcrumbs items={crumbs} />
                <div className="h-64 animate-pulse rounded-2xl bg-surface" />
            </div>
        );
    }

    const freeUntil = status.freeUntil;
    const slots = freeUntil === null ? [] : startSlotOptions(rules, state.clock, freeUntil);
    if (freeUntil === null || slots.length === 0) {
        return (
            <div className="flex flex-col gap-5">
                <Breadcrumbs items={crumbs} />
                <h1 className="text-3xl font-extrabold tracking-tight">Réservation impossible pour le moment</h1>
                <p className="max-w-prose text-muted">
                    {freeUntil === null
                        ? `Cette salle n'est pas libre en ce moment. ${unavailableSentence(status)}`
                        : `Elle n'est libre que jusqu'à ${formatClock(freeUntil)} : moins que la durée minimale de ${formatDuration(rules.reservation.minMinutes)}.`}{" "}
                    Revenez à la fiche de la salle pour voir ses prochains cours, ou cherchez une autre salle depuis
                    l&apos;accueil.
                </p>
                <Link
                    href={roomHref(room)}
                    className="min-h-11 self-start rounded-lg border border-line bg-surface px-4 py-2.5 font-medium hover:border-action"
                >
                    Retour à {room.id}
                </Link>
            </div>
        );
    }

    // the chosen slot can disappear as time passes; fall back to the first one still possible
    const start = startChoice === "now" || !slots.includes(startChoice) ? slots[0] : startChoice;
    const isNowChosen = start === slots[0];
    const durations = durationOptions(rules, start, freeUntil);
    const effectiveDuration = durations.includes(duration) ? duration : durations[durations.length - 1];
    const end = start + effectiveDuration;
    const candidate = { dateKey: state.clock.dateKey, start, end };
    const overlap = findOverlap(snapshot.reservations, candidate);

    const submit = (): void => {
        const result = campusActions().addReservation({
            roomId: room.id,
            dateKey: state.clock.dateKey,
            start,
            end,
            people,
        });
        if (result.saved === null) return;

        setConfirmed(result.saved);
        // the form is long on a phone; show the ticket from its top
        window.scrollTo({ top: 0 });
    };

    return (
        <div className="flex flex-col gap-5">
            <Breadcrumbs items={crumbs} />
            <header>
                <h1 className="text-3xl font-extrabold tracking-tight">Réserver {room.id}</h1>
                <p className="text-muted">
                    Simulation. La salle est libre jusqu&apos;à {formatClock(freeUntil)} : une réservation ne peut pas
                    aller plus loin.
                </p>
            </header>

            <form
                className="flex max-w-3xl flex-col gap-5"
                onSubmit={(event) => {
                    event.preventDefault();
                    if (overlap === null) submit();
                }}
            >
                <fieldset className="flex flex-col gap-2">
                    <legend className="mb-2 text-lg font-bold">Début</legend>
                    <div className="flex flex-wrap gap-2">
                        {slots.map((slot, index) => (
                            <ChoiceChip
                                key={slot}
                                name="start"
                                label={index === 0 ? `Maintenant (${formatClock(slot)})` : formatClock(slot)}
                                isChecked={index === 0 ? isNowChosen : start === slot}
                                onSelect={() => setStartChoice(index === 0 ? "now" : slot)}
                            />
                        ))}
                    </div>
                </fieldset>

                <fieldset className="flex flex-col gap-2">
                    <legend className="mb-2 text-lg font-bold">Durée</legend>
                    <div className="flex flex-wrap gap-2">
                        {durations.map((option) => (
                            <ChoiceChip
                                key={option}
                                name="duration"
                                label={formatDuration(option)}
                                isChecked={option === effectiveDuration}
                                onSelect={() => setDuration(option)}
                            />
                        ))}
                    </div>
                    <p className="text-sm text-muted">
                        De {formatDuration(rules.reservation.minMinutes)} à{" "}
                        {formatDuration(rules.reservation.maxMinutes)}, par tranches de{" "}
                        {formatDuration(rules.reservation.stepMinutes)}, sans dépasser {formatClock(freeUntil)}.
                    </p>
                </fieldset>

                <div className="flex flex-col gap-2">
                    <label htmlFor="people" className="text-lg font-bold">
                        Nombre de personnes
                    </label>
                    <select
                        id="people"
                        value={people}
                        onChange={(event) => setPeople(Number(event.target.value))}
                        className="min-h-11 w-40 rounded-lg border border-line bg-surface px-3"
                    >
                        {peopleOptions(room.capacityMin, room.capacityMax).map((option) => (
                            <option key={option} value={option}>
                                {option} {option > 1 ? "personnes" : "personne"}
                            </option>
                        ))}
                    </select>
                    <p className="text-sm text-muted">
                        Cette salle accueille de {room.capacityMin} à {room.capacityMax} personnes.
                    </p>
                </div>

                <div className="rounded-2xl border border-line bg-surface p-4" aria-live="polite">
                    <p className="text-sm text-muted">Votre réservation</p>
                    <p className="text-xl font-bold">
                        {room.id}, <span className="first-letter:uppercase">{formatDateKey(state.clock.dateKey)}</span>
                    </p>
                    <p className="text-xl font-bold">
                        {formatClock(start)} – {formatClock(end)} ({formatDuration(effectiveDuration)}), {people}{" "}
                        {people > 1 ? "personnes" : "personne"}
                    </p>
                </div>

                {overlap !== null && (
                    <div role="alert" className="flex gap-3 rounded-xl border-l-4 border-full bg-full-soft p-3">
                        <TriangleAlert aria-hidden="true" className="mt-0.5 size-5 shrink-0 text-full" />
                        <div>
                            <p className="font-bold">Vous avez déjà une réservation à cette heure-là.</p>
                            <p>
                                {overlap.id} : salle {overlap.roomId}, {formatClock(overlap.start)} –{" "}
                                {formatClock(overlap.end)}. Changez l&apos;heure, ou annulez l&apos;autre réservation
                                d&apos;abord.
                            </p>
                            <Link
                                href="/reservations"
                                className="mt-1 inline-block font-semibold text-action underline underline-offset-4"
                            >
                                Voir mes réservations
                            </Link>
                        </div>
                    </div>
                )}

                <button
                    type="submit"
                    disabled={overlap !== null}
                    className="min-h-14 rounded-xl bg-action px-6 text-lg font-bold text-white hover:bg-action-strong disabled:cursor-not-allowed disabled:bg-closed sm:self-start"
                >
                    Confirmer la réservation
                </button>
            </form>
        </div>
    );
}
