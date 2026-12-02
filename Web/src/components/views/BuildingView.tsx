"use client";

/**
 * Responsibility: the building screen: its crowding, alerts and floors, stacked top floor first like
 * the building itself.
 * @module
 */

import { ChevronRight, TriangleAlert } from "lucide-react";
import Link from "next/link";
import { useMemo } from "react";

import { AlertCard } from "@/components/AlertCard";
import { Breadcrumbs } from "@/components/Breadcrumbs";
import { floorHref, placeCrumbs } from "@/components/crumbs";
import { freeRoomsText } from "@/components/BuildingCard";
import { CrowdingBadge } from "@/components/ui/CrowdingBadge";
import { SeatMeter } from "@/components/ui/SeatMeter";
import type { CrowdingLevel } from "@/domain/crowding";
import { isAlertActive, isAlertAbout } from "@/domain/alerts";
import type { RoomStatus } from "@/domain/availability";
import { CAMPUS, findBuilding } from "@/domain/campus";
import { buildRoomFilters, hasActiveFilter } from "@/domain/filters";
import { NOISE_LABELS } from "@/domain/noise";
import { summarizeBuilding, summarizeFloor } from "@/domain/summary";
import { formatClock, parseTime } from "@/domain/time";
import { useCampusSnapshot, useCampusState } from "@/state/useCampus";

/** The crowding color of a row's left edge, a 6 px bar like on the home tiles. */
const LEVEL_EDGE: Readonly<Record<CrowdingLevel, string>> = {
    calm: "border-l-calm",
    moderate: "border-l-busy",
    full: "border-l-full",
};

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
        <div className="flex flex-col gap-6">
            <Breadcrumbs items={placeCrumbs(building, null, null, null)} />

            <header className="flex flex-col gap-4 sm:flex-row sm:items-stretch">
                <span
                    aria-hidden="true"
                    className={`flex min-h-24 min-w-24 items-center justify-center self-start rounded-tile border-[1.5px] border-ink border-l-[6px] bg-surface px-4 font-display text-[72px] leading-none font-bold sm:self-stretch ${
                        data === null ? "border-l-rule" : LEVEL_EDGE[data.summary.crowding.level]
                    }`}
                >
                    {building.shortName}
                </span>
                <div className="flex min-w-0 flex-1 flex-col justify-center gap-1">
                    <h1 className="text-[28px] font-bold sm:text-[44px]">{building.name}</h1>
                    <p className="text-ink-soft">
                        {building.entrance}. Ouvert de {formatClock(parseTime(building.open))} à{" "}
                        {formatClock(parseTime(building.close))}.
                    </p>
                </div>
                {data !== null && (
                    <div className="flex flex-col justify-center gap-2 sm:min-w-56 sm:items-end">
                        <span className="font-display text-[28px] leading-none font-bold">
                            {freeRoomsText(data.summary.freeRooms.length, isFiltered)}
                        </span>
                        <SeatMeter ratio={data.summary.crowding.ratio} level={data.summary.crowding.level} size="lg" />
                        <CrowdingBadge level={data.summary.crowding.level} ratio={data.summary.crowding.ratio} />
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

            <section aria-labelledby="floors-title" className="flex flex-col gap-3">
                <h2 id="floors-title" className="text-[28px] font-bold">
                    Étages
                </h2>
                {isFiltered && (
                    <p className="text-sm text-ink-soft">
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
                                    className={`group flex min-h-16 items-center gap-3 rounded-tile border-[1.5px] border-ink border-l-[6px] bg-surface p-3 hover:bg-route-soft sm:gap-4 ${
                                        summary === null ? "border-l-rule" : LEVEL_EDGE[summary.crowding.level]
                                    }`}
                                >
                                    <span className="flex w-14 shrink-0 flex-col items-center border-r border-rule pr-3">
                                        <span className="font-display text-[44px] leading-none font-bold">
                                            {floor.floor}
                                        </span>
                                        <span className="text-xs text-ink-soft">étage</span>
                                    </span>
                                    <span className="flex min-w-0 flex-1 flex-col gap-1.5">
                                        <span className="flex flex-wrap items-center gap-x-3 gap-y-1">
                                            <span className="text-lg font-semibold group-hover:underline">
                                                {floor.label}
                                            </span>
                                            {summary !== null && (
                                                <CrowdingBadge
                                                    level={summary.crowding.level}
                                                    ratio={summary.crowding.ratio}
                                                    size="sm"
                                                />
                                            )}
                                        </span>
                                        {summary === null ? (
                                            <span className="block h-4 w-40 animate-pulse rounded-tile bg-rule" />
                                        ) : (
                                            <>
                                                <SeatMeter
                                                    ratio={summary.crowding.ratio}
                                                    level={summary.crowding.level}
                                                    size="sm"
                                                />
                                                <span className="block text-sm text-ink-soft">
                                                    <span className="font-semibold text-ink">
                                                        {freeRoomsText(summary.freeRooms.length, isFiltered)}
                                                    </span>
                                                    , {floorDescription(summary.statuses)}
                                                </span>
                                            </>
                                        )}
                                        {summary !== null && summary.activeAlerts.length > 0 && (
                                            <span className="inline-flex items-start gap-1.5 self-start rounded-tile border-[1.5px] border-busy bg-busy/20 px-2 py-1 text-sm font-semibold">
                                                <TriangleAlert aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
                                                {summary.activeAlerts.map((alert) => alert.title).join(", ")}
                                            </span>
                                        )}
                                    </span>
                                    <ChevronRight aria-hidden="true" className="size-5 shrink-0 text-ink-soft" />
                                </Link>
                            </li>
                        );
                    })}
                </ol>
            </section>
        </div>
    );
}
