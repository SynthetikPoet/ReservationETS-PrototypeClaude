/**
 * Responsibility: the placeholder shown while a page reads its URL parameters.
 * @module
 */

/**
 * Shows grey blocks where the breadcrumb, title and content will appear.
 * @returns The placeholder.
 */
export function PageSkeleton() {
    return (
        <div className="flex flex-col gap-5" aria-busy="true" aria-label="Chargement">
            <div className="h-11 w-64 animate-pulse rounded-full bg-surface" />
            <div className="h-10 w-72 animate-pulse rounded-lg bg-surface" />
            <div className="h-48 animate-pulse rounded-2xl bg-surface" />
        </div>
    );
}
