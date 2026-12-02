"use client";

/**
 * Responsibility: the home screen: search, filters, favorites, building cards and campus map.
 * @module
 */

import { Bell, Star } from "lucide-react";
import Link from "next/link";
import { useMemo, useState } from "react";

import { BuildingCard } from "@/components/BuildingCard";
import { CampusMap } from "@/components/CampusMap";
import { FilterBar } from "@/components/FilterBar";
import { RoomListItem } from "@/components/RoomListItem";
import { SearchBox } from "@/components/SearchBox";
import { isAlertActive } from "@/domain/alerts";
import { computeRoomStatuses, type RoomStatus } from "@/domain/availability";
import { CAMPUS, findRoom } from "@/domain/campus";
import { buildRoomFilters, hasActiveFilter } from "@/domain/filters";
import { summarizeBuilding, type PlaceSummary } from "@/domain/summary";
import type { Room } from "@/domain/types";
import { campusActions, useCampusSnapshot, useCampusState } from "@/state/useCampus";

/** Matching rooms shown before "Afficher tout", so the building cards stay within reach. */
const FIRST_RESULTS = 6;
const MAX_TEAM_SIZE = Math.max(...CAMPUS.rooms.map((room) => room.capacityMax));

/**
 * Sorts matching rooms: those free the longest first, then the emptiest.
 * @param first A room status.
 * @param second Another room status.
 * @returns The sort order.
 */
function byLongestFree(first: RoomStatus, second: RoomStatus): number {
    const byTime = (second.minutesLeft ?? 0) - (first.minutesLeft ?? 0);
    if (byTime !== 0) return byTime;

    return second.freeSeats - first.freeSeats;
}

/**
 * Shows the home screen.
 * @returns The page content.
 */
export function HomeView() {
    const snapshot = useCampusSnapshot();
    const state = useCampusState();
    const selection = snapshot.filters;
    const isFiltered = hasActiveFilter(selection);
    const [isShowingAll, setIsShowingAll] = useState<boolean>(false);

    const summaries = useMemo(() => {
        const result = new Map<string, PlaceSummary>();
        if (state === null) return result;

        const filters = buildRoomFilters(selection);
        for (const building of CAMPUS.buildings) result.set(building.id, summarizeBuilding(state, building, filters));
        return result;
    }, [state, selection]);

    const matchingRooms = useMemo(() => {
        const rooms: RoomStatus[] = [];
        for (const summary of summaries.values()) rooms.push(...summary.freeRooms);
        return rooms.sort(byLongestFree);
    }, [summaries]);

    const favoriteStatuses = useMemo(() => {
        if (state === null) return [];

        const rooms = snapshot.favorites
            .map((id) => findRoom(CAMPUS, id))
            .filter((room): room is Room => room !== null);
        return computeRoomStatuses(state, rooms);
    }, [state, snapshot.favorites]);

    const activeAlerts = state === null ? [] : CAMPUS.alerts.filter((alert) => isAlertActive(alert, state.clock));
    const visibleMatches = isShowingAll ? matchingRooms : matchingRooms.slice(0, FIRST_RESULTS);

    return (
        <div className="flex flex-col gap-6">
            <section aria-labelledby="home-title" className="flex flex-col gap-4">
                <div>
                    <h1 id="home-title" className="text-3xl leading-tight font-extrabold tracking-tight sm:text-4xl">
                        Où travailler maintenant ?
                    </h1>
                    <p className="mt-1 text-muted">
                        L&apos;achalandage de chaque pavillon, mesuré en direct. Vert : calme. Jaune : moyen. Rouge :
                        plein.
                    </p>
                </div>
                <SearchBox />
                <FilterBar
                    selection={selection}
                    defaultTeamSize={CAMPUS.rules.defaultTeamSize}
                    maxTeamSize={MAX_TEAM_SIZE}
                    onChange={(next) => {
                        setIsShowingAll(false);
                        campusActions().setFilters(next);
                    }}
                />
            </section>

            {activeAlerts.length > 0 && (
                <Link
                    href="/alertes"
                    className="flex min-h-12 items-center gap-3 rounded-xl border border-moderate-mark bg-moderate-soft px-4 py-2 hover:border-moderate"
                >
                    <Bell aria-hidden="true" className="size-5 shrink-0 text-moderate" />
                    <span className="flex-1">
                        <span className="font-bold">
                            {activeAlerts.length} alerte{activeAlerts.length > 1 ? "s" : ""} en cours
                        </span>
                        <span className="text-muted"> : {activeAlerts.map((alert) => alert.title).join(", ")}</span>
                    </span>
                    <span className="font-semibold text-action">Voir les alertes</span>
                </Link>
            )}

            {isFiltered && state !== null && (
                <section aria-labelledby="matches-title" className="flex flex-col gap-3">
                    <h2 id="matches-title" className="text-xl font-bold" aria-live="polite">
                        {matchingRooms.length === 0
                            ? "Aucune salle libre ne correspond"
                            : `${matchingRooms.length} salle${matchingRooms.length > 1 ? "s" : ""} libre${
                                  matchingRooms.length > 1 ? "s" : ""
                              } maintenant`}
                    </h2>
                    {matchingRooms.length === 0 && (
                        <p className="text-muted">
                            Retirez un filtre ou réduisez la taille de l&apos;équipe pour voir plus de salles.
                        </p>
                    )}
                    <ul className="grid gap-2 md:grid-cols-2">
                        {visibleMatches.map((status) => (
                            <RoomListItem key={status.room.id} status={status} showPlace />
                        ))}
                    </ul>
                    {matchingRooms.length > FIRST_RESULTS && (
                        <button
                            type="button"
                            onClick={() => setIsShowingAll(!isShowingAll)}
                            className="min-h-11 self-start rounded-lg border border-line bg-surface px-4 font-medium hover:border-action"
                        >
                            {isShowingAll ? "Afficher moins" : `Afficher les ${matchingRooms.length} salles`}
                        </button>
                    )}
                </section>
            )}

            <section aria-labelledby="favorites-title" className="flex flex-col gap-3">
                <h2 id="favorites-title" className="flex items-center gap-2 text-xl font-bold">
                    <Star aria-hidden="true" className="size-5 fill-moderate-mark stroke-moderate" />
                    Mes favoris
                </h2>
                {snapshot.isReady && favoriteStatuses.length === 0 && (
                    <p className="rounded-xl border border-dashed border-line px-4 py-3 text-muted">
                        Ouvrez une salle et touchez « Ajouter aux favoris » pour la retrouver ici en un geste.
                    </p>
                )}
                {favoriteStatuses.length > 0 && (
                    <ul className="grid gap-2 md:grid-cols-2">
                        {favoriteStatuses.map((status) => (
                            <RoomListItem key={status.room.id} status={status} showPlace />
                        ))}
                    </ul>
                )}
            </section>

            <section aria-labelledby="buildings-title" className="grid gap-4 lg:grid-cols-[1fr_300px] lg:items-start">
                <div className="flex flex-col gap-3">
                    <h2 id="buildings-title" className="text-xl font-bold">
                        Pavillons
                    </h2>
                    <ul className="grid gap-3 sm:grid-cols-2">
                        {CAMPUS.buildings.map((building) => (
                            <li key={building.id}>
                                <BuildingCard
                                    building={building}
                                    summary={summaries.get(building.id) ?? null}
                                    isFiltered={isFiltered}
                                />
                            </li>
                        ))}
                    </ul>
                </div>
                <aside className="hidden lg:sticky lg:top-28 lg:block" aria-label="Plan du campus">
                    <CampusMap buildings={CAMPUS.buildings} summaries={summaries} />
                </aside>
            </section>
        </div>
    );
}
