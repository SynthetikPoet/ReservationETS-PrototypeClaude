"use client";

/**
 * Responsibility: the theme toggle (system / clair / sombre), remembered in localStorage. The
 * `data-theme` attribute on <html> is set before first paint by THEME_INIT_SCRIPT (see layout).
 * @module
 */

import { useSyncExternalStore } from "react";

export type ThemeChoice = "system" | "light" | "dark";

const STORAGE_KEY = "reservationets-theme";
const CHOICES: readonly { id: ThemeChoice; label: string }[] = [
    { id: "system", label: "Système" },
    { id: "light", label: "Clair" },
    { id: "dark", label: "Sombre" },
];

/** Runs inline in <head>: applies the saved theme before the first paint, so there is no flash. */
export const THEME_INIT_SCRIPT = `try{var t=localStorage.getItem("${STORAGE_KEY}");if(t==="light"||t==="dark")document.documentElement.dataset.theme=t}catch(e){}`;

const listeners = new Set<() => void>();

/**
 * Subscribes to choice changes made by this toggle.
 * @param listener Called after each change.
 * @returns The unsubscribe function.
 */
function subscribe(listener: () => void): () => void {
    listeners.add(listener);
    return () => listeners.delete(listener);
}

/**
 * Reads the choice in effect from the <html> attribute (set by THEME_INIT_SCRIPT or by this toggle).
 * @returns The choice, "system" when none is set.
 */
function readChoice(): ThemeChoice {
    const theme = document.documentElement.dataset.theme;
    return theme === "light" || theme === "dark" ? theme : "system";
}

/**
 * Applies and saves a choice.
 * @param choice The theme to use.
 */
function applyChoice(choice: ThemeChoice): void {
    if (choice === "system") delete document.documentElement.dataset.theme;
    else document.documentElement.dataset.theme = choice;
    try {
        if (choice === "system") localStorage.removeItem(STORAGE_KEY);
        else localStorage.setItem(STORAGE_KEY, choice);
    } catch {
        // storage blocked: the choice still applies to this visit
    }
    listeners.forEach((listener) => listener());
}

/**
 * Shows the three-way toggle.
 * @returns The radio group.
 */
export function ThemeToggle() {
    const choice = useSyncExternalStore(subscribe, readChoice, () => "system" as ThemeChoice);

    return (
        <div role="radiogroup" aria-label="Thème" className="flex rounded-full border border-paper/40 p-0.5">
            {CHOICES.map(({ id, label }) => (
                <button
                    key={id}
                    type="button"
                    role="radio"
                    aria-checked={choice === id}
                    onClick={() => {
                        applyChoice(id);
                    }}
                    className={`min-h-11 rounded-full px-3 text-sm font-medium ${
                        choice === id ? "bg-paper text-ink" : "text-paper hover:bg-paper/15"
                    }`}
                >
                    {label}
                </button>
            ))}
        </div>
    );
}
