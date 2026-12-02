"use client";

/**
 * Responsibility: the building screen: its crowding, alerts and floors, stacked top floor first like
 * the building itself.
 * @module
 */

import { ChevronRight, DoorOpen, TriangleAlert } from "lucide-react";
import Link from "next/link";
import { useMemo } from "react";

import { AlertCard } from "@/components/AlertCard";
import { Breadcrumbs } from "@/components/Breadcrumbs";
import { CrowdingMeter, CrowdingPill } from "@/components/CrowdingIndicator";
import { floorHref, placeCrumbs } from "@/components/crumbs";
import { freeRoomsText } from "@/components/BuildingCard";
import { isAlertActive, isAlertAbout } from "@/domain/alerts";
import type { RoomStatus } from "@/domain/availability";
import { CAMPUS, findBuilding } from "@/domain/campus";
import { buildRoomFilters, hasActiveFilter } from "@/domain/filters";
import { NOISE_LABELS } from "@/domain/noise";
import { summarizeBuilding, summarizeFloor } from "@/domain/summary";
import { formatClock, parseTime } from "@/domain/time";
import { useCampusSnapshot, useCampusState } from "@/state/useCampus";

/**
 * Describes a floor in one line: classes in progress and the quietest free room.
 * @param statuses The rooms of the floor.
 * @returns The summary text.
 */
function floorDescription(statuses: readonly RoomStatus[]): string {
    const inClass = statuses.filter((status) => status.classInProgress !== null).length;
    const free = statuses.filter((status) => status.isAvailable);
    const parts: string[] = [`${statuses.length} salles`];
    if (inClass > 0) parts.push(`${inClass} en cours`);

    let quietest: RoomStatus | null = null;
    for (const status of free) {
        if (quietest === null || status.noiseDb < quietest.noiseDb) quietest = status;
    }
    if (quietest !== null)
        parts.push(`la plus calme : ${quietest.room.number} (${NOISE_LABELS[quietest.noiseLevel].toLowerCase()})`);

    return parts.join(", ");
}

/**
 * Shows a building.
 * @param props The building id (already checked by the page).
 * @returns The page content.
 */
export function BuildingView({ buildingId }: { buildingId: string }) {
    const building = findBuilding(CAMPUS, buildingId);
    const state = useCampusState();
    const selection = useCampusSnapshot().filters;
    const isFiltered = hasActiveFilter(selection);

    const data = useMemo(() => {
        if (state === null || building === null) return null;

        const filters = buildRoomFilters(selection);
        return {
            summary: summarizeBuilding(state, building, filters),
            floors: building.floors.map((floor) => ({
                floor,
                summary: summarizeFloor(state, building, floor, filters),
            })),
        };
    }, [state, building, selection]);

    if (building === null) return null;

    const floorsTopFirst = [...building.floors].sort((first, second) => second.floor - first.floor);
    const floorSummaries = new Map(data?.floors.map((entry) => [entry.floor.floor, entry.summary]) ?? []);
    const alerts =
        state === null
            ? []
            : CAMPUS.alerts.filter(
                  (alert) => isAlertActive(alert, state.clock) && isAlertAbout(alert, building.id, null),
              );

    return (
        <div className="flex flex-col gap-5">
            <Breadcrumbs items={placeCrumbs(building, null, null, null)} />

            <header className="flex flex-col gap-4 rounded-2xl bg-surface p-4 sm:flex-row sm:items-center sm:p-5">
                <span
                    aria-hidden="true"
                    className="flex h-20 min-w-20 items-center justify-center self-start rounded-xl bg-ink px-3 text-6xl leading-none font-black text-white [font-stretch:75%]"
                >
                    {building.shortName}
                </span>
                <div className="flex-1">
                    <h1 className="text-3xl font-extrabold tracking-tight">{building.name}</h1>
                    <p className="mt-1 flex items-start gap-1.5 text-muted">
                        <DoorOpen aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
                        {building.entrance}. Ouvert de {formatClock(parseTime(building.open))} à{" "}
                        {formatClock(parseTime(building.close))}.
                    </p>
                </div>
                {data !== null && (
                    <div className="flex min-w-56 flex-col gap-2">
                        <div className="flex items-center justify-between gap-2">
                            <CrowdingPill crowding={data.summary.crowding} />
                            <span className="font-bold">
                                {freeRoomsText(data.summary.freeRooms.length, isFiltered)}
                            </span>
                        </div>
                        <CrowdingMeter crowding={data.summary.crowding} />
                    </div>
                )}
            </header>

            {alerts.length > 0 && (
                <section aria-label="Alertes en cours" className="flex flex-col gap-2">
                    {alerts.map((alert) => (
                        <AlertCard key={alert.id} alert={alert} isActive />
                    ))}
                </section>
            )}

            <section aria-labelledby="floors-title" className="flex flex-col gap-2">
                <h2 id="floors-title" className="text-xl font-bold">
                    Étages
                </h2>
                {isFiltered && (
                    <p className="text-sm text-muted">
                        Les nombres de salles tiennent compte de vos filtres de l&apos;accueil.
                    </p>
                )}
                <ol className="flex flex-col gap-2">
                    {floorsTopFirst.map((floor) => {
                        const summary = floorSummaries.get(floor.floor) ?? null;
                        return (
                            <li key={floor.floor}>
                                <Link
                                    href={floorHref(building, floor.floor)}
                                    className="group flex items-center gap-3 rounded-xl border border-line bg-surface p-3 hover:border-action sm:gap-4"
                                >
                                    <span className="flex w-14 shrink-0 flex-col items-center rounded-lg border-2 border-ink py-1">
                                        <span className="text-3xl leading-none font-black [font-stretch:75%]">
                                            {floor.floor}
                                        </span>
                                        <span className="text-[11px] text-muted">étage</span>
                                    </span>
                                    <span className="min-w-0 flex-1">
                                        <span className="flex flex-wrap items-center gap-2">
                                            <span className="text-lg font-bold group-hover:text-action">
                                                {floor.label}
                                            </span>
                                            {summary !== null && <CrowdingPill crowding={summary.crowding} />}
                                            {summary !== null && summary.activeAlerts.length > 0 && (
                                                <span className="inline-flex items-center gap-1 rounded-full bg-moderate-soft px-2 py-1 text-sm font-semibold text-moderate">
                                                    <TriangleAlert aria-hidden="true" className="size-4" />
                                                    {summary.activeAlerts.map((alert) => alert.title).join(", ")}
                                                </span>
                                            )}
                                        </span>
                                        {summary === null ? (
                                            <span className="mt-1 block h-4 w-48 animate-pulse rounded bg-paper" />
                                        ) : (
                                            <span className="mt-1 block text-sm text-muted">
                                                <span className="font-semibold text-ink">
                                                    {freeRoomsText(summary.freeRooms.length, isFiltered)}
                                                </span>
                                                , {floorDescription(summary.statuses)}
                                            </span>
                                        )}
                                    </span>
                                    <ChevronRight
                                        aria-hidden="true"
                                        className="size-5 shrink-0 text-muted group-hover:text-action"
                                    />
                                </Link>
                            </li>
                        );
                    })}
                </ol>
            </section>
        </div>
    );
}
