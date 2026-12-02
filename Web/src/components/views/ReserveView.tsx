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
            className={`inline-flex min-h-11 cursor-pointer items-center rounded-full border-[1.5px] px-4 font-display text-xl leading-none font-semibold has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-route ${
                isChecked ? "border-ink bg-ink text-surface" : "border-ink bg-surface hover:bg-route-soft"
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
    const people = `${reservation.people} ${reservation.people > 1 ? "personnes" : "personne"}`;
    return (
        <section aria-labelledby="confirm-title" className="flex flex-col gap-6">
            <div role="status" className="flex items-center gap-3">
                <CircleCheck aria-hidden="true" className="size-8 shrink-0 text-calm" />
                <h1 id="confirm-title" className="text-[28px] font-bold sm:text-[44px]">
                    Réservation confirmée
                </h1>
            </div>

            {/* the ticket: the room, the time, a dashed tear line, then the code */}
            <div className="relative max-w-xl overflow-hidden rounded-tile border-[1.5px] border-ink bg-surface">
                <div className="flex flex-col gap-1 p-5">
                    <p className="text-sm text-ink-soft">Salle</p>
                    <p className="font-display text-[72px] leading-none font-bold">{room.id}</p>
                    <p className="text-ink-soft">{building?.name}</p>
                    <p className="mt-3 font-display text-[44px] leading-none font-semibold">
                        {formatClock(reservation.start)} – {formatClock(reservation.end)}
                    </p>
                    <p className="first-letter:uppercase">{formatDateKey(reservation.dateKey)}</p>
                    <p className="text-ink-soft">
                        {formatDuration(reservation.end - reservation.start)}, {people}
                    </p>
                </div>

                <div className="relative">
                    <span
                        aria-hidden="true"
                        className="absolute -top-3 -left-3 size-6 rounded-full border-[1.5px] border-ink bg-paper"
                    />
                    <span
                        aria-hidden="true"
                        className="absolute -top-3 -right-3 size-6 rounded-full border-[1.5px] border-ink bg-paper"
                    />
                    <div className="mx-5 border-t-2 border-dashed border-ink-soft" />
                </div>

                <div className="flex flex-col gap-1 p-5">
                    <p className="text-sm text-ink-soft">Numéro de réservation</p>
                    <p className="font-display text-[44px] leading-none font-bold tracking-wider">{reservation.id}</p>
                </div>
            </div>

            <p className="flex max-w-xl items-start gap-2 text-sm text-ink-soft">
                <Info aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
                Rappel : une réservation dure au plus {formatDuration(CAMPUS.rules.reservation.maxMinutes)}. Notez votre
                numéro ; vous pourrez annuler dans « Mes réservations ».
            </p>
            <div className="flex flex-wrap gap-2">
                <Link
                    href={`${roomHref(room)}/itineraire`}
                    className="inline-flex min-h-12 items-center gap-2 rounded-tile bg-brand px-5 font-semibold text-paper hover:opacity-90"
                >
                    <Navigation aria-hidden="true" className="size-5" />
                    Itinéraire vers la salle
                </Link>
                <Link
                    href="/reservations"
                    className="inline-flex min-h-12 items-center gap-2 rounded-tile border-[1.5px] border-ink bg-surface px-5 font-semibold hover:bg-route-soft"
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
            <div className="flex flex-col gap-6">
                <Breadcrumbs items={crumbs} />
                <Confirmation reservation={confirmed} room={room} />
            </div>
        );
    }

    if (!room.reservable) {
        return (
            <div className="flex flex-col gap-6">
                <Breadcrumbs items={crumbs} />
                <h1 className="text-[28px] font-bold sm:text-[44px]">Premier arrivé, premier servi</h1>
                <p className="max-w-prose text-ink-soft">
                    La salle {room.id} ({room.kindLabel.toLowerCase()}) ne se réserve pas : les places sont à qui arrive
                    en premier. L&apos;itinéraire vous y mène.
                </p>
                <Link
                    href={`${roomHref(room)}/itineraire`}
                    className="inline-flex min-h-12 items-center gap-2 self-start rounded-tile bg-brand px-5 font-semibold text-paper hover:opacity-90"
                >
                    <Navigation aria-hidden="true" className="size-5" />
                    Itinéraire
                </Link>
            </div>
        );
    }

    if (state === null || status === null) {
        return (
            <div className="flex flex-col gap-6">
                <Breadcrumbs items={crumbs} />
                <div className="h-64 animate-pulse rounded-tile bg-rule" />
            </div>
        );
    }

    const freeUntil = status.freeUntil;
    const slots = freeUntil === null ? [] : startSlotOptions(rules, state.clock, freeUntil);
    if (freeUntil === null || slots.length === 0) {
        return (
            <div className="flex flex-col gap-6">
                <Breadcrumbs items={crumbs} />
                <h1 className="text-[28px] font-bold sm:text-[44px]">Réservation impossible pour le moment</h1>
                <p className="max-w-prose text-ink-soft">
                    {freeUntil === null
                        ? `Cette salle n'est pas libre en ce moment. ${unavailableSentence(status)}`
                        : `Elle n'est libre que jusqu'à ${formatClock(freeUntil)} : moins que la durée minimale de ${formatDuration(rules.reservation.minMinutes)}.`}{" "}
                    Revenez à la fiche de la salle pour voir ses prochains cours, ou cherchez une autre salle depuis
                    l&apos;accueil.
                </p>
                <Link
                    href={roomHref(room)}
                    className="inline-flex min-h-11 items-center self-start rounded-tile border-[1.5px] border-ink bg-surface px-4 font-medium hover:bg-route-soft"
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
        <div className="flex flex-col gap-6">
            <Breadcrumbs items={crumbs} />
            <header>
                <h1 className="text-[28px] font-bold sm:text-[44px]">Réserver {room.id}</h1>
                <p className="text-ink-soft">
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
                    <legend className="mb-2 text-xl font-semibold">Début</legend>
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
                    <legend className="mb-2 text-xl font-semibold">Durée</legend>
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
                    <p className="text-sm text-ink-soft">
                        De {formatDuration(rules.reservation.minMinutes)} à{" "}
                        {formatDuration(rules.reservation.maxMinutes)}, par tranches de{" "}
                        {formatDuration(rules.reservation.stepMinutes)}, sans dépasser {formatClock(freeUntil)}.
                    </p>
                </fieldset>

                <div className="flex flex-col gap-2">
                    <label htmlFor="people" className="text-xl font-semibold">
                        Nombre de personnes
                    </label>
                    <select
                        id="people"
                        value={people}
                        onChange={(event) => setPeople(Number(event.target.value))}
                        className="min-h-11 w-full max-w-48 rounded-tile border-[1.5px] border-ink bg-surface px-3"
                    >
                        {peopleOptions(room.capacityMin, room.capacityMax).map((option) => (
                            <option key={option} value={option}>
                                {option} {option > 1 ? "personnes" : "personne"}
                            </option>
                        ))}
                    </select>
                    <p className="text-sm text-ink-soft">
                        Cette salle accueille de {room.capacityMin} à {room.capacityMax} personnes.
                    </p>
                </div>

                <div className="rounded-tile border-[1.5px] border-dashed border-ink bg-surface p-4" aria-live="polite">
                    <p className="text-sm text-ink-soft">Votre réservation</p>
                    <p className="font-display text-[44px] leading-none font-bold">{room.id}</p>
                    <p className="mt-1 font-display text-[28px] leading-none font-semibold">
                        {formatClock(start)} – {formatClock(end)}
                    </p>
                    <p className="mt-1 text-lg">
                        <span className="first-letter:uppercase">{formatDateKey(state.clock.dateKey)}</span>,{" "}
                        {formatDuration(effectiveDuration)}, {people} {people > 1 ? "personnes" : "personne"}
                    </p>
                </div>

                {overlap !== null && (
                    <div
                        role="alert"
                        className="flex gap-3 rounded-tile border-[1.5px] border-ink border-l-[6px] border-l-full bg-full-soft p-3"
                    >
                        <TriangleAlert aria-hidden="true" className="mt-0.5 size-5 shrink-0" />
                        <div>
                            <p className="font-bold">Vous avez déjà une réservation à cette heure-là.</p>
                            <p>
                                {overlap.id} : salle {overlap.roomId}, {formatClock(overlap.start)} –{" "}
                                {formatClock(overlap.end)}. Changez l&apos;heure, ou annulez l&apos;autre réservation
                                d&apos;abord.
                            </p>
                            <Link
                                href="/reservations"
                                className="mt-1 inline-flex min-h-11 items-center font-semibold text-route underline underline-offset-4"
                            >
                                Voir mes réservations
                            </Link>
                        </div>
                    </div>
                )}

                <button
                    type="submit"
                    disabled={overlap !== null}
                    className="min-h-14 rounded-tile bg-brand px-6 text-lg font-semibold text-paper hover:opacity-90 disabled:cursor-not-allowed disabled:bg-ink-soft disabled:opacity-60 sm:self-start"
                >
                    Confirmer la réservation
                </button>
            </form>
        </div>
    );
}
