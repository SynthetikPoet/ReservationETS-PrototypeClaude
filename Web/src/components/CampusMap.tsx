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
const BAR_WIDTH = 2.4;
const LEVEL_FILL: Readonly<Record<CrowdingLevel, string>> = {
    calm: "fill-calm",
    moderate: "fill-busy",
    full: "fill-full",
};

/**
 * Draws the crowding shape at a position (circle, triangle or square, like CrowdingShape).
 * @param props The level and the center.
 * @returns The SVG shape.
 */
function MapMark({ level, x, y }: { level: CrowdingLevel; x: number; y: number }) {
    const radius = 3;
    const shared = {
        className: `${LEVEL_FILL[level]} stroke-ink`,
        strokeWidth: 1.5,
        vectorEffect: "non-scaling-stroke" as const,
    };
    if (level === "calm") return <circle cx={x} cy={y} r={radius} {...shared} />;
    if (level === "moderate") {
        return (
            <path
                d={`M${x} ${y - radius} L${x + radius} ${y + radius * 0.8} L${x - radius} ${y + radius * 0.8} Z`}
                strokeLinejoin="round"
                {...shared}
            />
        );
    }
    return <rect x={x - radius} y={y - radius} width={radius * 2} height={radius * 2} {...shared} />;
}

/**
 * Shows the map, drawn like a site plan: hairline grid, outlined blocks, the street at the bottom.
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
        <figure className="rounded-[2px] border-[1.5px] border-ink bg-surface p-3">
            <figcaption className="mb-2 px-1 font-display text-xl leading-none font-semibold">
                Plan du campus
            </figcaption>
            <svg viewBox="0 0 100 100" className="block h-auto w-full" role="group" aria-label="Plan du campus">
                <defs>
                    <pattern id="campus-grid" width="10" height="10" patternUnits="userSpaceOnUse">
                        <path d="M10 0 H0 V10" fill="none" className="stroke-rule" strokeWidth="0.3" />
                    </pattern>
                </defs>
                <rect x="0" y="0" width="100" height="100" className="fill-paper" />
                <rect x="0" y="0" width="100" height="100" fill="url(#campus-grid)" />
                <rect x="0" y="90" width="100" height="6" className="fill-surface stroke-ink" strokeWidth="1" vectorEffect="non-scaling-stroke" />
                <text x="50" y="94.2" textAnchor="middle" className="fill-ink-soft" fontSize="3.2">
                    rue Notre-Dame Ouest
                </text>
                {buildings.map((building) => {
                    const summary = summaries.get(building.id) ?? null;
                    const half = BLOCK_SIZE / 2;
                    const left = building.map.x - half;
                    const top = building.map.y - half;
                    const label =
                        summary === null
                            ? building.name
                            : `${building.name} : ${CROWDING_LABELS[summary.crowding.level]}, ${formatPercent(summary.crowding.ratio)}`;
                    return (
                        <Link key={building.id} href={buildingHref(building)} aria-label={label} className="group">
                            <rect
                                x={left}
                                y={top}
                                width={BLOCK_SIZE}
                                height={BLOCK_SIZE}
                                strokeWidth="1.5"
                                vectorEffect="non-scaling-stroke"
                                className="fill-surface stroke-ink group-hover:fill-route-soft group-hover:stroke-route group-focus-visible:stroke-route"
                            />
                            {summary !== null && (
                                <rect
                                    x={left}
                                    y={top}
                                    width={BAR_WIDTH}
                                    height={BLOCK_SIZE}
                                    className={LEVEL_FILL[summary.crowding.level]}
                                />
                            )}
                            <text
                                x={building.map.x + BAR_WIDTH / 2}
                                y={building.map.y + 1}
                                textAnchor="middle"
                                dominantBaseline="middle"
                                className="fill-ink font-display font-bold"
                                fontSize={building.shortName.length > 1 ? 4.5 : 9}
                            >
                                {building.shortName}
                            </text>
                            {summary !== null && (
                                <MapMark
                                    level={summary.crowding.level}
                                    x={building.map.x + half}
                                    y={building.map.y - half}
                                />
                            )}
                        </Link>
                    );
                })}
            </svg>
        </figure>
    );
}
