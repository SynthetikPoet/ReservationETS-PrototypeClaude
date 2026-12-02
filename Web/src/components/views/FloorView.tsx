"use client";

/**
 * Responsibility: the floor screen: the schematic plan and the list of its rooms.
 * @module
 */

import { useMemo } from "react";

import { AlertCard } from "@/components/AlertCard";
import { Breadcrumbs } from "@/components/Breadcrumbs";
import { CrowdingPill } from "@/components/CrowdingIndicator";
import { placeCrumbs } from "@/components/crumbs";
import { FloorPlan } from "@/components/FloorPlan";
import { RoomListItem } from "@/components/RoomListItem";
import { CAMPUS, findBuilding, findFloor } from "@/domain/campus";
import { summarizeFloor } from "@/domain/summary";
import { useCampusState } from "@/state/useCampus";

/**
 * Shows a floor.
 * @param props The building id and floor number (already checked by the page).
 * @returns The page content.
 */
export function FloorView({ buildingId, floorNumber }: { buildingId: string; floorNumber: number }) {
    const building = findBuilding(CAMPUS, buildingId);
    const floor = building === null ? null : findFloor(building, floorNumber);
    const state = useCampusState();

    const summary = useMemo(
        () =>
            state === null || building === null || floor === null ? null : summarizeFloor(state, building, floor, []),
        [state, building, floor],
    );

    if (building === null || floor === null) return null;

    // free rooms first, so the useful ones are at the top of the list
    const statuses =
        summary === null
            ? []
            : [...summary.statuses].sort((first, second) => Number(second.isAvailable) - Number(first.isAvailable));

    return (
        <div className="flex flex-col gap-5">
            <Breadcrumbs items={placeCrumbs(building, floor, null, null)} />

            <header className="flex flex-wrap items-end justify-between gap-3">
                <div>
                    <p className="text-muted">{building.name}</p>
                    <h1 className="text-3xl font-extrabold tracking-tight">{floor.label}</h1>
                </div>
                {summary !== null && (
                    <div className="flex items-center gap-3">
                        <CrowdingPill crowding={summary.crowding} />
                        <span className="font-bold">
                            {summary.freeRooms.length} salle{summary.freeRooms.length > 1 ? "s" : ""} libre
                            {summary.freeRooms.length > 1 ? "s" : ""} sur {summary.statuses.length}
                        </span>
                    </div>
                )}
            </header>

            {summary !== null && summary.activeAlerts.length > 0 && (
                <section aria-label="Alertes sur cet étage" className="flex flex-col gap-2">
                    {summary.activeAlerts.map((alert) => (
                        <AlertCard key={alert.id} alert={alert} isActive />
                    ))}
                </section>
            )}

            <div className="grid gap-5 lg:grid-cols-[minmax(0,3fr)_minmax(0,2fr)] lg:items-start">
                <section aria-labelledby="plan-title" className="flex flex-col gap-2">
                    <h2 id="plan-title" className="text-xl font-bold">
                        Plan de l&apos;étage
                    </h2>
                    {summary === null ? (
                        <div className="aspect-[16/10] animate-pulse rounded-xl bg-surface" />
                    ) : (
                        <FloorPlan
                            floor={floor}
                            statuses={summary.statuses}
                            highlightRoomId={null}
                            route={null}
                            isInteractive
                            title={`Plan du ${floor.label}, ${building.name}. Touchez une salle pour l'ouvrir.`}
                        />
                    )}
                    <p className="text-sm text-muted">
                        Touchez une salle sur le plan ou dans la liste pour voir ses détails.
                    </p>
                </section>

                <section aria-labelledby="rooms-title" className="flex flex-col gap-2">
                    <h2 id="rooms-title" className="text-xl font-bold">
                        Salles
                    </h2>
                    <ul className="flex flex-col gap-2">
                        {statuses.map((status) => (
                            <RoomListItem key={status.room.id} status={status} />
                        ))}
                    </ul>
                </section>
            </div>
        </div>
    );
}
