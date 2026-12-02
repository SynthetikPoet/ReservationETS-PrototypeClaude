import type { Metadata } from "next";

import { ReservationsView } from "@/components/views/ReservationsView";

export const metadata: Metadata = { title: "Mes réservations" };

/**
 * The user's bookings (Mes réservations).
 * @returns The page.
 */
export default function ReservationsPage() {
    return <ReservationsView />;
}
