import type { Metadata } from "next";

import { AlertsView } from "@/components/views/AlertsView";

export const metadata: Metadata = { title: "Alertes" };

/**
 * Alert list (Alertes).
 * @returns The page.
 */
export default function AlertsPage() {
    return <AlertsView />;
}
