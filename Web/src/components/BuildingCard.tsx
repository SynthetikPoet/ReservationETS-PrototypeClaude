/**
 * Responsibility: one building on the home screen: crowding (shape + label + % + meter), free rooms
 * and active alerts.
 * @module
 */

import { TriangleAlert } from "lucide-react";
import Link from "next/link";

import { CrowdingMeter, CrowdingPill } from "@/components/CrowdingIndicator";
import { buildingHref } from "@/components/crumbs";
import type { PlaceSummary } from "@/domain/summary";
import { formatClock, parseTime } from "@/domain/time";
import type { Building } from "@/domain/types";

/**
 * Formats "3 salles libres" with the right plural, or the filtered wording.
 * @param count The number of rooms.
 * @param isFiltered True when filters narrow the count.
 * @returns The text.
 */
export function freeRoomsText(count: number, isFiltered: boolean): string {
    const noun = count > 1 ? "salles" : "salle";
    if (isFiltered) return `${count} ${noun} ${count > 1 ? "correspondent" : "correspond"}`;

    return `${count} ${noun} ${count > 1 ? "libres" : "libre"}`;
}

/** Props of the card. `summary` is null while the live data loads. */
interface BuildingCardProps {
    building: Building;
    summary: PlaceSummary | null;
    isFiltered: boolean;
}

/**
 * Shows a building card.
 * @param props See BuildingCardProps.
 * @returns The card, a link to the building.
 */
export function BuildingCard({ building, summary, isFiltered }: BuildingCardProps) {
    return (
        <Link
            href={buildingHref(building)}
            className="group flex h-full flex-col gap-3 rounded-2xl border border-line bg-surface p-4 hover:border-action"
        >
            <span className="flex items-start gap-3">
                <span
                    aria-hidden="true"
                    className="flex h-14 min-w-14 items-center justify-center rounded-lg bg-ink px-2 text-4xl leading-none font-black text-white [font-stretch:75%]"
                >
                    {building.shortName}
                </span>
                <span className="min-w-0 flex-1">
                    <span className="block text-lg leading-tight font-bold group-hover:text-action">
                        {building.name}
                    </span>
                    <span className="block text-sm text-muted">
                        {building.floors.length} étages, ouvert de{" "}
                        <span className="whitespace-nowrap">
                            {formatClock(parseTime(building.open))} à {formatClock(parseTime(building.close))}
                        </span>
                    </span>
                </span>
            </span>

            {summary === null ? (
                <span className="block h-16 animate-pulse rounded-lg bg-paper" aria-label="Chargement" />
            ) : (
                <>
                    <span className="flex flex-wrap items-center justify-between gap-2">
                        <CrowdingPill crowding={summary.crowding} />
                        <span
                            className={`text-base font-bold ${summary.freeRooms.length === 0 ? "text-full" : "text-ink"}`}
                        >
                            {freeRoomsText(summary.freeRooms.length, isFiltered)}
                        </span>
                    </span>
                    <CrowdingMeter crowding={summary.crowding} />
                    {summary.activeAlerts.length > 0 && (
                        <span className="flex items-start gap-2 rounded-lg bg-moderate-soft px-2.5 py-2 text-sm text-ink">
                            <TriangleAlert aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-moderate" />
                            <span>
                                <span className="font-semibold">Alerte : </span>
                                {summary.activeAlerts.map((alert) => alert.title).join(", ")}
                            </span>
                        </span>
                    )}
                </>
            )}
        </Link>
    );
}
