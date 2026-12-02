/**
 * Responsibility: draw the shape that goes with a crowding level (circle, triangle, square), so the
 * level is readable without color.
 * @module
 */

import type { CrowdingLevel } from "@/domain/crowding";

const GLYPH_COLORS: Readonly<Record<CrowdingLevel, string>> = {
    calm: "fill-calm",
    moderate: "fill-moderate-mark",
    full: "fill-full",
};

/**
 * Shows the shape of a crowding level. Decorative: the label next to it carries the meaning.
 * @param props The level and the size in pixels.
 * @returns The SVG glyph.
 */
export function StatusGlyph({ level, size = 14 }: { level: CrowdingLevel; size?: number }) {
    return (
        <svg width={size} height={size} viewBox="0 0 16 16" aria-hidden="true" className="shrink-0">
            {level === "calm" && <circle cx="8" cy="8" r="7" className={GLYPH_COLORS[level]} />}
            {level === "moderate" && <path d="M8 1 L15.5 14.5 H0.5 Z" className={GLYPH_COLORS[level]} />}
            {level === "full" && (
                <rect x="1.5" y="1.5" width="13" height="13" rx="1.5" className={GLYPH_COLORS[level]} />
            )}
        </svg>
    );
}
