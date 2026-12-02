/**
 * Responsibility: the always-visible "Accueil › Pavillon B › 2e étage › B-2504" trail (SPEC §5).
 * @module
 */

import { ChevronLeft, ChevronRight } from "lucide-react";
import Link from "next/link";

/** One step of the trail. The last one is the current page and has no link (`href` null). */
export interface Crumb {
    label: string;
    href: string | null;
}

/**
 * Shows the trail. On a phone, a "back" link to the parent comes first for a big touch target.
 * @param props The steps, from Accueil to the current page.
 * @returns The navigation landmark.
 */
export function Breadcrumbs({ items }: { items: readonly Crumb[] }) {
    const parent = items.length >= 2 ? items[items.length - 2] : null;
    return (
        <nav aria-label="Fil d'Ariane" className="mb-4 flex items-center gap-2">
            {parent !== null && parent.href !== null && (
                <Link
                    href={parent.href}
                    aria-label={`Retour : ${parent.label}`}
                    className="inline-flex size-11 shrink-0 items-center justify-center rounded-full border border-line bg-surface text-ink hover:border-action hover:text-action"
                >
                    <ChevronLeft aria-hidden="true" className="size-5" />
                </Link>
            )}
            <ol className="flex min-w-0 flex-wrap items-center gap-x-1 gap-y-0.5 text-sm text-muted">
                {items.map((item, index) => (
                    <li key={item.label} className="flex items-center gap-1">
                        {index > 0 && <ChevronRight aria-hidden="true" className="size-3.5 shrink-0 opacity-60" />}
                        {item.href === null ? (
                            <span aria-current="page" className="font-semibold text-ink">
                                {item.label}
                            </span>
                        ) : (
                            <Link
                                href={item.href}
                                className="rounded py-1 underline-offset-4 hover:text-action hover:underline"
                            >
                                {item.label}
                            </Link>
                        )}
                    </li>
                ))}
            </ol>
        </nav>
    );
}
