/**
 * Responsibility: a crowding level as shape + label + percentage (circle Calme, triangle Moyen,
 * square Plein). Props: `level` CrowdingLevel, `ratio` 0..1 (omit to hide the percent), `size`
 * "sm" | "md" (default "md").
 * @module
 */

import { CROWDING_LABELS, formatPercent, type CrowdingLevel } from "@/domain/crowding";

const SHAPE_COLORS: Readonly<Record<CrowdingLevel, string>> = {
    calm: "fill-calm",
    moderate: "fill-busy",
    full: "fill-full",
};

/** Props of the badge. */
interface CrowdingBadgeProps {
    level: CrowdingLevel;
    ratio?: number;
    size?: "sm" | "md";
}

/**
 * Draws the shape of a level. Decorative: the label next to it carries the meaning.
 * @param props The level and the size in pixels.
 * @returns The SVG shape.
 */
export function CrowdingShape({ level, size }: { level: CrowdingLevel; size: number }) {
    return (
        <svg width={size} height={size} viewBox="0 0 16 16" aria-hidden="true" className="shrink-0">
            {level === "calm" && <circle cx="8" cy="8" r="6.5" className={SHAPE_COLORS[level]} />}
            {level === "moderate" && <path d="M8 1.5 L15 14.5 H1 Z" className={SHAPE_COLORS[level]} />}
            {level === "full" && <rect x="2" y="2" width="12" height="12" className={SHAPE_COLORS[level]} />}
            <g className="stroke-ink" fill="none" strokeWidth="1.5">
                {level === "calm" && <circle cx="8" cy="8" r="6.5" />}
                {level === "moderate" && <path d="M8 1.5 L15 14.5 H1 Z" strokeLinejoin="round" />}
                {level === "full" && <rect x="2" y="2" width="12" height="12" />}
            </g>
        </svg>
    );
}

/**
 * Shows "▲ Moyen 62 %".
 * @param props See CrowdingBadgeProps.
 * @returns The badge.
 */
export function CrowdingBadge({ level, ratio, size = "md" }: CrowdingBadgeProps) {
    const isSmall = size === "sm";
    return (
        <span className={`inline-flex items-center gap-1.5 font-semibold ${isSmall ? "text-sm" : "text-base"}`}>
            <CrowdingShape level={level} size={isSmall ? 14 : 18} />
            {CROWDING_LABELS[level]}
            {ratio !== undefined && <span className="font-display font-bold">{formatPercent(ratio)}</span>}
        </span>
    );
}
