/**
 * Responsibility: decide which alerts are active or upcoming and which places they affect.
 *
 * Alert times have no date: an alert applies to the current (simulated) day.
 * @module
 */

import { parseTime } from "@/domain/time";
import type { AlertSeverity, CampusAlert, SimClock } from "@/domain/types";

/** Sort order: the most serious alert first. */
export const SEVERITY_ORDER: Readonly<Record<AlertSeverity, number>> = { critical: 0, warning: 1, info: 2 };

/** The French label of each severity. */
export const SEVERITY_LABELS: Readonly<Record<AlertSeverity, string>> = {
    critical: "Critique",
    warning: "Avertissement",
    info: "Information",
};

/**
 * Checks whether an alert is in effect now.
 * @param alert The alert.
 * @param clock The simulated clock.
 * @returns True when start ≤ now < end.
 */
export function isAlertActive(alert: CampusAlert, clock: SimClock): boolean {
    return parseTime(alert.start) <= clock.minutes && clock.minutes < parseTime(alert.end);
}

/**
 * Checks whether an alert starts later today.
 * @param alert The alert.
 * @param clock The simulated clock.
 * @returns True when the alert has not started yet.
 */
export function isAlertUpcoming(alert: CampusAlert, clock: SimClock): boolean {
    return clock.minutes < parseTime(alert.start);
}

/**
 * Checks whether an alert covers a building, or one floor of it.
 * @param alert The alert.
 * @param buildingId The building id.
 * @param floor The floor number, or null to ask about the building as a whole (any floor counts).
 * @returns True when the alert covers that place.
 */
export function isAlertAbout(alert: CampusAlert, buildingId: string, floor: number | null): boolean {
    if (alert.buildingId !== buildingId) return false;
    if (floor === null || alert.floor === null) return true;

    return alert.floor === floor;
}

/**
 * Checks whether an alert makes a room unavailable (SPEC §3): a critical alert on its building or
 * floor, or a closure notice (info) aimed at its floor. Warnings never block a room.
 * @param alert The alert.
 * @param buildingId The room's building.
 * @param floor The room's floor.
 * @returns True when the alert blocks rooms there while it is active.
 */
export function isBlockingAlert(alert: CampusAlert, buildingId: string, floor: number): boolean {
    if (!isAlertAbout(alert, buildingId, floor)) return false;
    if (alert.severity === "critical") return true;

    return alert.severity === "info" && alert.floor === floor;
}

/**
 * Lists the alerts that are active or still to come today, most serious first, then by start time.
 * @param alerts Every alert.
 * @param clock The simulated clock.
 * @returns The current and upcoming alerts.
 */
export function relevantAlerts(alerts: readonly CampusAlert[], clock: SimClock): CampusAlert[] {
    const result = alerts.filter((alert) => isAlertActive(alert, clock) || isAlertUpcoming(alert, clock));
    result.sort((first, second) => {
        const bySeverity = SEVERITY_ORDER[first.severity] - SEVERITY_ORDER[second.severity];
        if (bySeverity !== 0) return bySeverity;

        return parseTime(first.start) - parseTime(second.start);
    });
    return result;
}

/**
 * Lists the alerts active now on a building or floor.
 * @param alerts Every alert.
 * @param clock The simulated clock.
 * @param buildingId The building id.
 * @param floor The floor number, or null for the whole building.
 * @returns The active alerts there.
 */
export function activeAlertsAt(
    alerts: readonly CampusAlert[],
    clock: SimClock,
    buildingId: string,
    floor: number | null,
): CampusAlert[] {
    return alerts.filter((alert) => isAlertActive(alert, clock) && isAlertAbout(alert, buildingId, floor));
}
