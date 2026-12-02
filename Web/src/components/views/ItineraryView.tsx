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

    const lastIndex = itinerary.steps.length - 1;

    return (
        <div className="flex flex-col gap-6">
            <Breadcrumbs items={placeCrumbs(building, floor, room, "Itinéraire")} />

            <header className="flex flex-col gap-1">
                <h1 className="text-[28px] font-bold sm:text-[44px]">Itinéraire vers {room.id}</h1>
                <p className="text-ink-soft">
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

            <div className="grid gap-6 lg:grid-cols-[minmax(0,2fr)_minmax(0,3fr)] lg:items-start">
                <section aria-labelledby="steps-title" className="flex flex-col gap-3">
                    <h2 id="steps-title" className="text-[28px] font-bold">
                        Étapes
                    </h2>
                    {/* a transit line: one route-colored rail, one stop per step, the last stop is the room */}
                    <ol className="flex flex-col">
                        {itinerary.steps.map((step, index) => {
                            const isLast = index === lastIndex;
                            return (
                                <li key={step} className="relative flex gap-4 pb-6 last:pb-0">
                                    {!isLast && (
                                        <span
                                            aria-hidden="true"
                                            className="absolute top-9 bottom-0 left-[14px] w-1 bg-route"
                                        />
                                    )}
                                    <span
                                        aria-hidden="true"
                                        className={`relative flex size-8 shrink-0 items-center justify-center rounded-full border-[3px] border-route font-display text-lg leading-none font-bold ${
                                            isLast ? "bg-route text-paper" : "bg-surface text-ink"
                                        }`}
                                    >
                                        {index + 1}
                                    </span>
                                    <p className={`pt-0.5 ${isLast ? "font-semibold" : ""}`}>{step}</p>
                                </li>
                            );
                        })}
                    </ol>
                </section>

                <section aria-labelledby="route-plan-title" className="flex flex-col gap-3">
                    <h2 id="route-plan-title" className="text-[28px] font-bold">
                        Sur le plan du {floor.label}
                    </h2>
                    {statuses === null ? (
                        <div className="aspect-[16/10] animate-pulse rounded-tile bg-rule" />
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
                    className="flex min-h-12 items-center justify-center gap-2 self-start rounded-tile bg-brand px-5 font-semibold text-paper hover:opacity-90"
                >
                    <CalendarPlus aria-hidden="true" className="size-5" />
                    Réserver cette salle
                </Link>
            )}
        </div>
    );
}
