/**
 * Responsibility: show a crowding level as shape + label + percentage, with an optional meter.
 * @module
 */

import { StatusGlyph } from "@/components/StatusGlyph";
import { CROWDING_LABELS, formatPercent, type Crowding, type CrowdingLevel } from "@/domain/crowding";

/** Text and background classes per level. */
export const LEVEL_STYLES: Readonly<Record<CrowdingLevel, { text: string; soft: string; bar: string }>> = {
    calm: { text: "text-calm", soft: "bg-calm-soft", bar: "bg-calm" },
    moderate: { text: "text-moderate", soft: "bg-moderate-soft", bar: "bg-moderate-mark" },
    full: { text: "text-full", soft: "bg-full-soft", bar: "bg-full" },
};

/** The meter is split in ten cells, like an occupancy board, so 62 % reads as "six cells and a bit". */
const METER_CELLS = 10;

/**
 * Shows "▲ Moyen 62 %" as a pill.
 * @param props The crowding.
 * @returns The pill.
 */
export function CrowdingPill({ crowding }: { crowding: Crowding }) {
    const style = LEVEL_STYLES[crowding.level];
    return (
        <span
            className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-sm font-semibold ${style.soft} ${style.text}`}
        >
            <StatusGlyph level={crowding.level} size={12} />
            {CROWDING_LABELS[crowding.level]}
            <span className="font-bold">{formatPercent(crowding.ratio)}</span>
        </span>
    );
}

/**
 * Shows the crowding as a ten-cell meter with its percentage spelled out for screen readers.
 * @param props The crowding.
 * @returns The meter.
 */
export function CrowdingMeter({ crowding }: { crowding: Crowding }) {
    const style = LEVEL_STYLES[crowding.level];
    const percent = Math.round(crowding.ratio * 100);
    const cellShare = 100 / METER_CELLS;
    return (
        <div
            role="meter"
            aria-valuemin={0}
            aria-valuemax={100}
            aria-valuenow={percent}
            aria-label={`Achalandage ${percent} %, ${CROWDING_LABELS[crowding.level]}`}
            className="flex gap-0.5"
        >
            {Array.from({ length: METER_CELLS }, (_, index) => {
                const fill = Math.max(0, Math.min(1, (percent - index * cellShare) / cellShare));
                return (
                    <span key={index} className="relative h-2 flex-1 overflow-hidden rounded-[2px] bg-line/70">
                        <span
                            className={`absolute inset-y-0 left-0 ${style.bar}`}
                            style={{ width: `${fill * 100}%` }}
                        />
                    </span>
                );
            })}
        </div>
    );
}
