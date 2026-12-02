/**
 * Responsibility: turn a measured noise level in dB into a named level (SPEC §3).
 * @module
 */

import type { Rules } from "@/domain/types";

/** Noise levels, from quietest to loudest. */
export type NoiseLevel = "silent" | "quiet" | "lively" | "loud";

/** The French label of each level. */
export const NOISE_LABELS: Readonly<Record<NoiseLevel, string>> = {
    silent: "Silencieux",
    quiet: "Calme",
    lively: "Animé",
    loud: "Bruyant",
};

/** Report §5.5: users could not tell a quiet room from an official silent zone. */
export const NOISE_EXPLANATION = "Calme = niveau sonore mesuré en ce moment, pas une zone de silence officielle.";

/**
 * Classifies a noise reading with `rules.noise`.
 * @param rules The rules from campus.json.
 * @param noiseDb The measured noise in dB.
 * @returns The noise level.
 */
export function noiseLevel(rules: Rules, noiseDb: number): NoiseLevel {
    if (noiseDb < rules.noise.silentBelowDb) return "silent";
    if (noiseDb < rules.noise.quietBelowDb) return "quiet";
    if (noiseDb < rules.noise.moderateBelowDb) return "lively";

    return "loud";
}

/**
 * Checks whether a level counts as quiet for the "Au calme" filter.
 * @param level The noise level.
 * @returns True for Silencieux and Calme.
 */
export function isQuietLevel(level: NoiseLevel): boolean {
    return level === "silent" || level === "quiet";
}
