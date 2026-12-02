"use client";

/**
 * Responsibility: the alert list: active and upcoming alerts, most serious first.
 * @module
 */

import { Building2 } from "lucide-react";
import Link from "next/link";

import { AlertCard } from "@/components/AlertCard";
import { Breadcrumbs } from "@/components/Breadcrumbs";
import { floorHref, buildingHref } from "@/components/crumbs";
import { isAlertActive, relevantAlerts } from "@/domain/alerts";
import { CAMPUS, findBuilding } from "@/domain/campus";
import type { CampusAlert } from "@/domain/types";
import { useCampusSnapshot } from "@/state/useCampus";

/**
 * Links an alert to the place it affects.
 * @param props The alert.
 * @returns The link, or nothing when the building is unknown.
 */
function PlaceLink({ alert }: { alert: CampusAlert }) {
    const building = findBuilding(CAMPUS, alert.buildingId);
    if (building === null) return null;

    const href = alert.floor === null ? buildingHref(building) : floorHref(building, alert.floor);
    return (
        <Link
            href={href}
            className="mt-1 ml-11 inline-flex min-h-11 items-center gap-1.5 font-semibold text-action underline-offset-4 hover:underline"
        >
            <Building2 aria-hidden="true" className="size-4" />
            Voir {alert.floor === null ? building.name : "l'étage"}
        </Link>
    );
}

/**
 * Shows the alerts.
 * @returns The page content.
 */
export function AlertsView() {
    const clock = useCampusSnapshot().clock;
    const alerts = clock === null ? [] : relevantAlerts(CAMPUS.alerts, clock);
    const active = clock === null ? [] : alerts.filter((alert) => isAlertActive(alert, clock));
    const upcoming = clock === null ? [] : alerts.filter((alert) => !isAlertActive(alert, clock));

    return (
        <div className="flex flex-col gap-5">
            <Breadcrumbs
                items={[
                    { label: "Accueil", href: "/" },
                    { label: "Alertes", href: null },
                ]}
            />
            <h1 className="text-3xl font-extrabold tracking-tight">Alertes</h1>
            <p className="-mt-3 max-w-prose text-muted">
                Une alerte critique ou une fermeture d&apos;étage rend les salles touchées indisponibles. Un
                avertissement ne bloque rien, mais peut changer votre chemin.
            </p>

            {clock === null && <div className="h-32 animate-pulse rounded-2xl bg-surface" />}

            {clock !== null && (
                <section aria-labelledby="active-title" className="flex flex-col gap-2">
                    <h2 id="active-title" className="text-xl font-bold">
                        En cours ({active.length})
                    </h2>
                    {active.length === 0 && <p className="text-muted">Aucune alerte en cours.</p>}
                    <ul className="flex flex-col gap-2">
                        {active.map((alert) => (
                            <li key={alert.id}>
                                <AlertCard alert={alert} isActive />
                                <PlaceLink alert={alert} />
                            </li>
                        ))}
                    </ul>
                </section>
            )}

            {clock !== null && (
                <section aria-labelledby="upcoming-alerts-title" className="flex flex-col gap-2">
                    <h2 id="upcoming-alerts-title" className="text-xl font-bold">
                        Plus tard aujourd&apos;hui ({upcoming.length})
                    </h2>
                    {upcoming.length === 0 && <p className="text-muted">Rien de prévu pour le reste de la journée.</p>}
                    <ul className="flex flex-col gap-2">
                        {upcoming.map((alert) => (
                            <li key={alert.id}>
                                <AlertCard alert={alert} isActive={false} />
                                <PlaceLink alert={alert} />
                            </li>
                        ))}
                    </ul>
                </section>
            )}
        </div>
    );
}
