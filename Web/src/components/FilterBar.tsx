"use client";

/**
 * Responsibility: the four home filters as toggle chips, with the team-size stepper and a line that
 * says what the active filters guarantee.
 * @module
 */

import { Ear, Minus, Plug, Plus, User, Users, X, type LucideIcon } from "lucide-react";

import {
    buildRoomFilters,
    emptySelection,
    hasActiveFilter,
    type FilterId,
    type FilterSelection,
} from "@/domain/filters";

const CHIP_ICONS: Readonly<Record<FilterId, LucideIcon>> = {
    solo: User,
    quiet: Ear,
    team: Users,
    outlets: Plug,
};

const CHIP_LABELS: Readonly<Record<FilterId, string>> = {
    solo: "Seul",
    quiet: "Au calme",
    team: "En équipe",
    outlets: "Prises électriques",
};

const FILTER_ORDER: readonly FilterId[] = ["solo", "quiet", "team", "outlets"];
const MIN_TEAM_SIZE = 2;

/** Props of the bar. */
interface FilterBarProps {
    selection: FilterSelection;
    defaultTeamSize: number;
    /** The largest room's capacity: no team can be bigger. */
    maxTeamSize: number;
    onChange: (selection: FilterSelection) => void;
}

/**
 * Shows the filters.
 * @param props See FilterBarProps.
 * @returns The filter group.
 */
export function FilterBar({ selection, defaultTeamSize, maxTeamSize, onChange }: FilterBarProps) {
    const descriptions = buildRoomFilters(selection).map((filter) => filter.description);
    const setTeamSize = (teamSize: number): void =>
        onChange({ ...selection, teamSize: Math.min(maxTeamSize, Math.max(MIN_TEAM_SIZE, teamSize)) });

    return (
        <section aria-labelledby="filters-title" className="flex flex-col gap-2">
            <h2 id="filters-title" className="text-base font-medium text-ink-soft">
                Je cherche une salle pour travailler…
            </h2>
            <div className="flex flex-wrap items-center gap-2">
                {FILTER_ORDER.map((id) => {
                    const Icon = CHIP_ICONS[id];
                    const isOn = selection[id];
                    return (
                        <button
                            key={id}
                            type="button"
                            aria-pressed={isOn}
                            onClick={() => onChange({ ...selection, [id]: !isOn })}
                            className={`inline-flex min-h-11 items-center gap-2 rounded-full border-[1.5px] px-4 font-medium ${
                                isOn
                                    ? "border-ink bg-ink text-paper"
                                    : "border-ink bg-surface text-ink hover:bg-route-soft"
                            }`}
                        >
                            <Icon aria-hidden="true" className="size-4" />
                            {CHIP_LABELS[id]}
                            {id === "team" && isOn && <span className="font-bold">({selection.teamSize})</span>}
                        </button>
                    );
                })}
                {hasActiveFilter(selection) && (
                    <button
                        type="button"
                        onClick={() => onChange(emptySelection(defaultTeamSize))}
                        className="inline-flex min-h-11 items-center gap-1 rounded-full px-3 text-sm font-medium text-route underline-offset-4 hover:underline"
                    >
                        <X aria-hidden="true" className="size-4" />
                        Effacer
                    </button>
                )}
            </div>

            {selection.team && (
                <div className="flex flex-wrap items-center gap-3 rounded-[2px] border-[1.5px] border-ink bg-surface px-3 py-2">
                    <span id="team-size-label" className="font-medium">
                        Taille de l&apos;équipe (personnes)
                    </span>
                    <div role="group" aria-labelledby="team-size-label" className="flex items-center gap-1">
                        <button
                            type="button"
                            aria-label="Une personne de moins"
                            disabled={selection.teamSize <= MIN_TEAM_SIZE}
                            onClick={() => setTeamSize(selection.teamSize - 1)}
                            className="inline-flex size-11 items-center justify-center rounded-[2px] border-[1.5px] border-ink hover:bg-route-soft disabled:opacity-40"
                        >
                            <Minus aria-hidden="true" className="size-4" />
                        </button>
                        <output
                            aria-live="polite"
                            className="w-10 text-center font-display text-[28px] leading-none font-bold"
                        >
                            {selection.teamSize}
                        </output>
                        <button
                            type="button"
                            aria-label="Une personne de plus"
                            disabled={selection.teamSize >= maxTeamSize}
                            onClick={() => setTeamSize(selection.teamSize + 1)}
                            className="inline-flex size-11 items-center justify-center rounded-[2px] border-[1.5px] border-ink hover:bg-route-soft disabled:opacity-40"
                        >
                            <Plus aria-hidden="true" className="size-4" />
                        </button>
                    </div>
                </div>
            )}

            {descriptions.length > 0 && (
                <p className="text-sm text-ink-soft" aria-live="polite">
                    Salles libres maintenant avec : {descriptions.join(", ").toLowerCase()}.
                </p>
            )}
        </section>
    );
}
