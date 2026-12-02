"use client";

/**
 * Responsibility: the star that adds a room to, or removes it from, the user's favorites.
 * @module
 */

import { Star } from "lucide-react";

import { campusActions, useCampusSnapshot } from "@/state/useCampus";

/**
 * Shows the favorite toggle. It is a toggle button, so screen readers announce "pressed".
 * @param props The room id.
 * @returns The button.
 */
export function FavoriteButton({ roomId }: { roomId: string }) {
    const snapshot = useCampusSnapshot();
    const isFavorite = snapshot.favorites.includes(roomId);
    return (
        <button
            type="button"
            aria-pressed={isFavorite}
            disabled={!snapshot.isReady}
            onClick={() => campusActions().toggleFavorite(roomId)}
            className={`inline-flex min-h-11 items-center gap-2 rounded-lg border px-3 font-medium ${
                isFavorite
                    ? "border-moderate-mark bg-moderate-soft text-ink"
                    : "border-line bg-surface text-ink hover:border-action"
            }`}
        >
            <Star
                aria-hidden="true"
                className={`size-5 ${isFavorite ? "fill-moderate-mark stroke-moderate" : "stroke-current"}`}
            />
            {isFavorite ? "Dans mes favoris" : "Ajouter aux favoris"}
        </button>
    );
}
