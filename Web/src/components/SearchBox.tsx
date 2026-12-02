"use client";

/**
 * Responsibility: the search bar that jumps straight to a room or building (user 3), as an
 * accessible combobox.
 * @module
 */

import { Building2, DoorOpen, Search } from "lucide-react";
import { useRouter } from "next/navigation";
import { useId, useMemo, useState, type KeyboardEvent } from "react";

import { buildingHref, roomHref } from "@/components/crumbs";
import { CAMPUS } from "@/domain/campus";
import { searchCampus, type SearchResult } from "@/domain/search";

/**
 * Gets the URL a result leads to.
 * @param result The search result.
 * @returns The path.
 */
function resultHref(result: SearchResult): string {
    return result.kind === "room" ? roomHref(result.room) : buildingHref(result.building);
}

/**
 * Shows the search bar and its suggestions.
 * @returns The search form.
 */
export function SearchBox() {
    const router = useRouter();
    const listId = useId();
    const [query, setQuery] = useState<string>("");
    const [activeIndex, setActiveIndex] = useState<number>(0);
    const results = useMemo(() => searchCampus(CAMPUS, query), [query]);
    const isOpen = query.trim().length > 0;

    const go = (result: SearchResult | undefined): void => {
        if (result === undefined) return;

        router.push(resultHref(result));
    };

    const onKeyDown = (event: KeyboardEvent<HTMLInputElement>): void => {
        if (event.key === "ArrowDown") {
            event.preventDefault();
            setActiveIndex((index) => Math.min(index + 1, results.length - 1));
        } else if (event.key === "ArrowUp") {
            event.preventDefault();
            setActiveIndex((index) => Math.max(index - 1, 0));
        } else if (event.key === "Escape") {
            setQuery("");
        }
    };

    return (
        <form
            role="search"
            className="relative"
            onSubmit={(event) => {
                event.preventDefault();
                go(results[activeIndex]);
            }}
        >
            <label htmlFor={`${listId}-input`} className="sr-only">
                Rechercher une salle ou un pavillon
            </label>
            <Search
                aria-hidden="true"
                className="pointer-events-none absolute top-1/2 left-4 size-5 -translate-y-1/2 text-muted"
            />
            <input
                id={`${listId}-input`}
                type="search"
                role="combobox"
                aria-expanded={isOpen}
                aria-controls={listId}
                aria-autocomplete="list"
                aria-activedescendant={isOpen && results.length > 0 ? `${listId}-${activeIndex}` : undefined}
                autoComplete="off"
                placeholder="Ex. : B-2504, 2504, Bibliothèque"
                value={query}
                onChange={(event) => {
                    setQuery(event.target.value);
                    setActiveIndex(0);
                }}
                onKeyDown={onKeyDown}
                className="h-13 w-full rounded-xl border border-line bg-surface pr-4 pl-12 text-base placeholder:text-muted/80 focus:border-action"
            />
            {isOpen && (
                <ul
                    id={listId}
                    role="listbox"
                    aria-label="Résultats"
                    className="absolute inset-x-0 top-full z-20 mt-1 max-h-96 overflow-auto rounded-xl border border-line bg-surface p-1 shadow-lg shadow-ink/10"
                >
                    {results.length === 0 && (
                        <li className="px-3 py-3 text-sm text-muted">
                            Aucune salle ne correspond. Essayez un numéro comme 2504 ou un pavillon comme « B ».
                        </li>
                    )}
                    {results.map((result, index) => (
                        <li
                            key={result.kind === "room" ? result.room.id : `building-${result.building.id}`}
                            id={`${listId}-${index}`}
                            role="option"
                            aria-selected={index === activeIndex}
                            onMouseDown={(event) => event.preventDefault()}
                            onClick={() => go(result)}
                            onMouseEnter={() => setActiveIndex(index)}
                            className={`flex min-h-11 cursor-pointer items-center gap-3 rounded-lg px-3 py-2 ${
                                index === activeIndex ? "bg-action-soft" : ""
                            }`}
                        >
                            {result.kind === "room" ? (
                                <>
                                    <DoorOpen aria-hidden="true" className="size-5 shrink-0 text-muted" />
                                    <span className="font-bold [font-stretch:85%]">{result.room.id}</span>
                                    <span className="truncate text-sm text-muted">
                                        {result.room.kindLabel}, {result.building.name}
                                    </span>
                                </>
                            ) : (
                                <>
                                    <Building2 aria-hidden="true" className="size-5 shrink-0 text-muted" />
                                    <span className="font-bold">{result.building.name}</span>
                                    <span className="text-sm text-muted">{result.building.floors.length} étages</span>
                                </>
                            )}
                        </li>
                    ))}
                </ul>
            )}
        </form>
    );
}
