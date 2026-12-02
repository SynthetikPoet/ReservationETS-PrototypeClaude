import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";

import { PageSkeleton } from "@/components/PageSkeleton";
import { ReserveView } from "@/components/views/ReserveView";
import { CAMPUS, findRoom } from "@/domain/campus";

/**
 * Prerenders every room.
 * @returns One entry per room.
 */
export function generateStaticParams(): { roomId: string }[] {
    return CAMPUS.rooms.map((room) => ({ roomId: room.id }));
}

/**
 * Names the page after the room.
 * @param props The route params.
 * @returns The page metadata.
 */
export async function generateMetadata({ params }: PageProps<"/salle/[roomId]/reserver">): Promise<Metadata> {
    const { roomId } = await params;
    const room = findRoom(CAMPUS, roomId);
    return { title: room === null ? "Salle introuvable" : `Réserver ${room.id}` };
}

/**
 * Reads the URL parameters and renders the view, or the 404 page for an unknown id.
 * @param props The route params.
 * @returns The view.
 */
async function ReservePageContent({ params }: PageProps<"/salle/[roomId]/reserver">) {
    const { roomId } = await params;
    if (findRoom(CAMPUS, roomId) === null) notFound();

    return <ReserveView roomId={roomId} />;
}

/**
 * Booking page (Réserver). The URL is read inside Suspense, so the page shell renders instantly.
 * @param props The route params.
 * @returns The page.
 */
export default function ReservePage(props: PageProps<"/salle/[roomId]/reserver">) {
    return (
        <Suspense fallback={<PageSkeleton />}>
            <ReservePageContent {...props} />
        </Suspense>
    );
}
