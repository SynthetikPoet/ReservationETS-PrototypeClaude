/**
 * Responsibility: the campus mini-map of the home screen (desktop): each building at its `map`
 * position, marked with its crowding shape and color.
 * @module
 */

import Link from "next/link";

import { buildingHref } from "@/components/crumbs";
import { CROWDING_LABELS, formatPercent, type CrowdingLevel } from "@/domain/crowding";
import type { PlaceSummary } from "@/domain/summary";
import type { Building } from "@/domain/types";

const BLOCK_SIZE = 15;
const MARK_FILL: Readonly<Record<CrowdingLevel, string>> = {
    calm: "fill-calm",
    moderate: "fill-moderate-mark",
    full: "fill-full",
};

/**
 * Draws the crowding shape at a position (circle, triangle or square, like StatusGlyph).
 * @param props The level and the center.
 * @returns The SVG shape.
 */
function MapMark({ level, x, y }: { level: CrowdingLevel; x: number; y: number }) {
    const radius = 3;
    if (level === "calm") return <circle cx={x} cy={y} r={radius} className={MARK_FILL[level]} />;
    if (level === "moderate") {
        return (
            <path
                d={`M${x} ${y - radius} L${x + radius} ${y + radius * 0.8} L${x - radius} ${y + radius * 0.8} Z`}
                className={MARK_FILL[level]}
            />
        );
    }
    return (
        <rect
            x={x - radius}
            y={y - radius}
            width={radius * 2}
            height={radius * 2}
            rx={0.6}
            className={MARK_FILL[level]}
        />
    );
}

/**
 * Shows the map.
 * @param props The buildings and their summaries (by building id; empty while loading).
 * @returns The figure.
 */
export function CampusMap({
    buildings,
    summaries,
}: {
    buildings: readonly Building[];
    summaries: ReadonlyMap<string, PlaceSummary>;
}) {
    return (
        <figure className="rounded-2xl border border-line bg-surface p-3">
            <figcaption className="mb-2 px-1 text-sm font-semibold">Plan du campus</figcaption>
            <svg viewBox="0 0 100 100" className="block h-auto w-full" role="group" aria-label="Plan du campus">
                <rect x="0" y="0" width="100" height="100" rx="3" className="fill-paper" />
                <rect x="0" y="90" width="100" height="6" className="fill-line" />
                <text x="50" y="94.2" textAnchor="middle" className="fill-muted" fontSize="3.2">
                    rue Notre-Dame Ouest
                </text>
                {buildings.map((building) => {
                    const summary = summaries.get(building.id) ?? null;
                    const half = BLOCK_SIZE / 2;
                    const label =
                        summary === null
                            ? building.name
                            : `${building.name} : ${CROWDING_LABELS[summary.crowding.level]}, ${formatPercent(summary.crowding.ratio)}`;
                    return (
                        <Link key={building.id} href={buildingHref(building)} aria-label={label} className="group">
                            <rect
                                x={building.map.x - half}
                                y={building.map.y - half}
                                width={BLOCK_SIZE}
                                height={BLOCK_SIZE}
                                rx="1.5"
                                className="fill-ink group-hover:fill-action group-focus-visible:fill-action"
                            />
                            <text
                                x={building.map.x}
                                y={building.map.y + 1}
                                textAnchor="middle"
                                dominantBaseline="middle"
                                className="fill-white font-black [font-stretch:75%]"
                                fontSize={building.shortName.length > 1 ? 4.5 : 7}
                            >
                                {building.shortName}
                            </text>
                            {summary !== null && (
                                <>
                                    <circle
                                        cx={building.map.x + half}
                                        cy={building.map.y - half}
                                        r="4.4"
                                        className="fill-white"
                                    />
                                    <MapMark
                                        level={summary.crowding.level}
                                        x={building.map.x + half}
                                        y={building.map.y - half}
                                    />
                                </>
                            )}
                        </Link>
                    );
                })}
            </svg>
        </figure>
    );
}
