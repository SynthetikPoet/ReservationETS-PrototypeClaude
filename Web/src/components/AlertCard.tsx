/**
 * Responsibility: show one campus alert with its severity (icon + word + color), place and hours.
 * @module
 */

import { Info, OctagonAlert, TriangleAlert, type LucideIcon } from "lucide-react";

import { SEVERITY_LABELS } from "@/domain/alerts";
import { CAMPUS, findBuilding } from "@/domain/campus";
import { formatClock, parseTime } from "@/domain/time";
import type { AlertSeverity, CampusAlert } from "@/domain/types";

const SEVERITY_STYLES: Readonly<Record<AlertSeverity, { Icon: LucideIcon; box: string; icon: string }>> = {
    critical: { Icon: OctagonAlert, box: "border-full bg-full-soft", icon: "text-full" },
    warning: { Icon: TriangleAlert, box: "border-moderate-mark bg-moderate-soft", icon: "text-moderate" },
    info: { Icon: Info, box: "border-action/40 bg-action-soft", icon: "text-action" },
};

/**
 * Describes where an alert applies, e.g. "Pavillon E, 3e étage".
 * @param alert The alert.
 * @returns The place text.
 */
export function alertPlace(alert: CampusAlert): string {
    const building = findBuilding(CAMPUS, alert.buildingId);
    const name = building?.name ?? alert.buildingId;
    if (alert.floor === null || building === null) return `${name}, tout le pavillon`;

    const floor = building.floors.find((candidate) => candidate.floor === alert.floor);
    return `${name}, ${floor?.label ?? alert.floor}`;
}

/**
 * Shows an alert.
 * @param props The alert, whether it is active now, and whether to show the full message.
 * @returns The alert box.
 */
export function AlertCard({
    alert,
    isActive,
    isCompact = false,
}: {
    alert: CampusAlert;
    isActive: boolean;
    isCompact?: boolean;
}) {
    const style = SEVERITY_STYLES[alert.severity];
    return (
        <article className={`flex gap-3 rounded-xl border-l-4 p-3 ${style.box}`}>
            <style.Icon aria-hidden="true" className={`mt-0.5 size-5 shrink-0 ${style.icon}`} />
            <div className="min-w-0">
                <p className="text-sm">
                    <span className="font-semibold">{SEVERITY_LABELS[alert.severity]}</span>
                    {", "}
                    {isActive ? "en cours" : "à venir"}, de {formatClock(parseTime(alert.start))} à{" "}
                    {formatClock(parseTime(alert.end))}
                </p>
                <h3 className="font-bold">{alert.title}</h3>
                <p className="text-sm text-muted">{alertPlace(alert)}</p>
                {!isCompact && <p className="mt-1">{alert.message}</p>}
            </div>
        </article>
    );
}
