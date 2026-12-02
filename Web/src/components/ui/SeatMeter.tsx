/**
 * Responsibility: the seat meter, the signature element of the design: ten pips filled in proportion
 * to occupancy and colored by the crowding level. Fills left to right once on first display.
 * Props: `ratio` 0..1 (occupancy), `level` CrowdingLevel (color), `size` "sm" | "md" | "lg" (default
 * "md"), `label` optional accessible name (default "Occupation N %").
 * @module
 */

import type { CrowdingLevel } from "@/domain/crowding";

const PIP_COUNT = 10;
/** About 600 ms in total: each pip starts 55 ms after the previous one and takes 60 ms. */
const PIP_DELAY_MS = 55;

const LEVEL_FILL: Readonly<Record<CrowdingLevel, string>> = {
    calm: "bg-calm",
    moderate: "bg-busy",
    full: "bg-full",
};

const SIZE_CLASSES = {
    sm: "h-2.5 w-2",
    md: "h-3.5 w-3",
    lg: "h-5 w-4",
} as const;

/** Props of the meter. */
interface SeatMeterProps {
    ratio: number;
    level: CrowdingLevel;
    size?: keyof typeof SIZE_CLASSES;
    label?: string;
}

/**
 * Shows the ten-pip meter.
 * @param props See SeatMeterProps.
 * @returns The meter.
 */
export function SeatMeter({ ratio, level, size = "md", label }: SeatMeterProps) {
    const percent = Math.round(Math.max(0, Math.min(1, ratio)) * 100);
    const filled = Math.round((percent / 100) * PIP_COUNT);
    return (
        <div
            role="meter"
            aria-valuemin={0}
            aria-valuemax={100}
            aria-valuenow={percent}
            aria-label={label ?? `Occupation ${percent} %`}
            className="flex items-center gap-[3px]"
        >
            {Array.from({ length: PIP_COUNT }, (_, index) => {
                const isFilled = index < filled;
                return (
                    <span
                        key={index}
                        aria-hidden="true"
                        className={`block ${SIZE_CLASSES[size]} rounded-[1px] border border-ink/70 ${
                            isFilled ? `${LEVEL_FILL[level]} pip-fill` : "bg-transparent"
                        }`}
                        style={isFilled ? { animationDelay: `${index * PIP_DELAY_MS}ms` } : undefined}
                    />
                );
            })}
        </div>
    );
}
