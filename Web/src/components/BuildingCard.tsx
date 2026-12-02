/**
 * Responsibility: one building tile on the home screen: huge letter, crowding bar and seat meter,
 * free rooms and active alerts.
 * @module
 */

import { TriangleAlert } from "lucide-react";
import Link from "next/link";

import { buildingHref } from "@/components/crumbs";
import { CrowdingBadge } from "@/components/ui/CrowdingBadge";
import { SeatMeter } from "@/components/ui/SeatMeter";
import { CROWDING_LABELS, type CrowdingLevel } from "@/domain/crowding";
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

const LEVEL_BAR: Readonly<Record<CrowdingLevel, string>> = {
    calm: "bg-calm",
    moderate: "bg-busy",
    full: "bg-full",
};

/** Props of the card. `summary` is null while the live data loads. */
interface BuildingCardProps {
    building: Building;
    summary: PlaceSummary | null;
    isFiltered: boolean;
}

/**
 * Shows a building tile.
 * @param props See BuildingCardProps.
 * @returns The tile, a link to the building.
 */
export function BuildingCard({ building, summary, isFiltered }: BuildingCardProps) {
    const freeCount = summary?.freeRooms.length ?? 0;
    const freeText = freeRoomsText(freeCount, isFiltered);
    const freeSuffix = freeText.slice(String(freeCount).length);
    return (
        <Link
            href={buildingHref(building)}
            className="group relative flex h-full flex-col gap-3 overflow-hidden rounded-[2px] border-[1.5px] border-ink bg-surface py-4 pr-4 pl-6 hover:bg-route-soft"
        >
            <span
                aria-hidden="true"
                className={`absolute inset-y-0 left-0 w-1.5 ${summary === null ? "bg-rule" : LEVEL_BAR[summary.crowding.level]}`}
            />
            <span className="flex items-start gap-4">
                <span
                    aria-hidden="true"
                    className={`min-w-14 font-display leading-[1.05] font-bold text-ink ${
                        building.shortName.length > 1 ? "text-[44px]" : "text-[72px]"
                    }`}
                >
                    {building.shortName}
                </span>
                <span className="min-w-0 flex-1 pt-1">
                    <span className="block text-xl leading-tight font-semibold group-hover:text-route">
                        {building.name}
                    </span>
                    <span className="block text-sm text-ink-soft">
                        {building.floors.length} étages, ouvert de{" "}
                        <span className="whitespace-nowrap">
                            {formatClock(parseTime(building.open))} à {formatClock(parseTime(building.close))}
                        </span>
                    </span>
                </span>
            </span>

            {summary === null ? (
                <span className="block h-16 animate-pulse bg-paper" aria-label="Chargement" />
            ) : (
                <>
                    <span className="flex flex-wrap items-end justify-between gap-x-3 gap-y-1">
                        <span className={freeCount === 0 ? "text-full" : "text-ink"}>
                            <span className="font-display text-[44px] leading-none font-bold">{freeCount}</span>
                            <span className="text-base font-semibold">{freeSuffix}</span>
                        </span>
                        <CrowdingBadge level={summary.crowding.level} ratio={summary.crowding.ratio} />
                    </span>
                    <SeatMeter
                        ratio={summary.crowding.ratio}
                        level={summary.crowding.level}
                        label={`Achalandage ${Math.round(summary.crowding.ratio * 100)} %, ${CROWDING_LABELS[summary.crowding.level]}`}
                    />
                    {summary.activeAlerts.length > 0 && (
                        <span className="flex items-start gap-2 border-[1.5px] border-ink bg-busy-soft px-2.5 py-2 text-sm text-ink">
                            <TriangleAlert aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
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
