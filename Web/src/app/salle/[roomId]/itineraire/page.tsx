import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";

import { PageSkeleton } from "@/components/PageSkeleton";
import { ItineraryView } from "@/components/views/ItineraryView";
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
export async function generateMetadata({ params }: PageProps<"/salle/[roomId]/itineraire">): Promise<Metadata> {
    const { roomId } = await params;
    const room = findRoom(CAMPUS, roomId);
    return { title: room === null ? "Salle introuvable" : `Itinéraire vers ${room.id}` };
}

/**
 * Reads the URL parameters and renders the view, or the 404 page for an unknown id.
 * @param props The route params.
 * @returns The view.
 */
async function ItineraryPageContent({ params }: PageProps<"/salle/[roomId]/itineraire">) {
    const { roomId } = await params;
    if (findRoom(CAMPUS, roomId) === null) notFound();

    return <ItineraryView roomId={roomId} />;
}

/**
 * Route page (Itinéraire). The URL is read inside Suspense, so the page shell renders instantly.
 * @param props The route params.
 * @returns The page.
 */
export default function ItineraryPage(props: PageProps<"/salle/[roomId]/itineraire">) {
    return (
        <Suspense fallback={<PageSkeleton />}>
            <ItineraryPageContent {...props} />
        </Suspense>
    );
}
