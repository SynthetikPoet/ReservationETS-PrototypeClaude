"use client";

/**
 * Responsibility: the route screen: numbered steps from the building entrance and the floor plan
 * with the path highlighted.
 * @module
 */

import { CalendarPlus } from "lucide-react";
import Link from "next/link";
import { useMemo } from "react";

import { AlertCard } from "@/components/AlertCard";
import { Breadcrumbs } from "@/components/Breadcrumbs";
import { placeCrumbs, roomHref } from "@/components/crumbs";
import { FloorPlan } from "@/components/FloorPlan";
import { activeAlertsAt } from "@/domain/alerts";
import { computeRoomStatuses } from "@/domain/availability";
import { CAMPUS, findBuilding, findFloor, findRoom, roomsOfFloor } from "@/domain/campus";
import { buildItinerary } from "@/domain/itinerary";
import { useCampusState } from "@/state/useCampus";

/**
 * Shows the route to a room.
 * @param props The room id (already checked by the page).
 * @returns The page content.
 */
export function ItineraryView({ roomId }: { roomId: string }) {
    const room = findRoom(CAMPUS, roomId);
    const building = room === null ? null : findBuilding(CAMPUS, room.buildingId);
    const floor = building === null || room === null ? null : findFloor(building, room.floor);
    const state = useCampusState();

    const itinerary = useMemo(
        () =>
            room === null || building === null || floor === null ? null : buildItinerary(CAMPUS, building, floor, room),
        [room, building, floor],
    );
    const statuses = useMemo(
        () => (state === null || floor === null ? null : computeRoomStatuses(state, roomsOfFloor(CAMPUS, floor))),
        [state, floor],
    );

    if (room === null || building === null || floor === null || itinerary === null) return null;

    const alerts = state === null ? [] : activeAlertsAt(CAMPUS.alerts, state.clock, building.id, floor.floor);

    return (
        <div className="flex flex-col gap-5">
            <Breadcrumbs items={placeCrumbs(building, floor, room, "Itinéraire")} />

            <header>
                <h1 className="text-3xl font-extrabold tracking-tight">Itinéraire vers {room.id}</h1>
                <p className="text-muted">
                    {building.name}, {floor.label}. Ce plan montre le chemin ; il ne réserve pas la salle.
                </p>
            </header>

            {alerts.length > 0 && (
                <section aria-label="À savoir avant d'y aller" className="flex flex-col gap-2">
                    {alerts.map((alert) => (
                        <AlertCard key={alert.id} alert={alert} isActive />
                    ))}
                </section>
            )}

            <div className="grid gap-5 lg:grid-cols-[minmax(0,2fr)_minmax(0,3fr)] lg:items-start">
                <section aria-labelledby="steps-title" className="flex flex-col gap-2">
                    <h2 id="steps-title" className="text-xl font-bold">
                        Étapes
                    </h2>
                    <ol className="flex flex-col">
                        {itinerary.steps.map((step, index) => (
                            <li key={step} className="relative flex gap-3 pb-4 last:pb-0">
                                {index < itinerary.steps.length - 1 && (
                                    <span
                                        aria-hidden="true"
                                        className="absolute top-9 bottom-0 left-[17px] w-0.5 bg-line"
                                    />
                                )}
                                <span
                                    aria-hidden="true"
                                    className={`relative flex size-9 shrink-0 items-center justify-center rounded-full text-lg font-black [font-stretch:75%] ${
                                        index === itinerary.steps.length - 1
                                            ? "bg-action text-white"
                                            : "bg-ink text-white"
                                    }`}
                                >
                                    {index + 1}
                                </span>
                                <p className="pt-1.5">{step}</p>
                            </li>
                        ))}
                    </ol>
                </section>

                <section aria-labelledby="route-plan-title" className="flex flex-col gap-2">
                    <h2 id="route-plan-title" className="text-xl font-bold">
                        Sur le plan du {floor.label}
                    </h2>
                    {statuses === null ? (
                        <div className="aspect-[16/10] animate-pulse rounded-xl bg-surface" />
                    ) : (
                        <FloorPlan
                            floor={floor}
                            statuses={statuses}
                            highlightRoomId={room.id}
                            route={itinerary.path}
                            isInteractive={false}
                            title={`Plan du ${floor.label} avec le trajet de l'ascenseur à la salle ${room.id}, à ${
                                itinerary.side === "left" ? "gauche" : "droite"
                            } du corridor.`}
                        />
                    )}
                </section>
            </div>

            {room.reservable && (
                <Link
                    href={`${roomHref(room)}/reserver`}
                    className="flex min-h-12 items-center justify-center gap-2 self-start rounded-xl bg-action px-5 font-bold text-white hover:bg-action-strong"
                >
                    <CalendarPlus aria-hidden="true" className="size-5" />
                    Réserver cette salle
                </Link>
            )}
        </div>
    );
}
