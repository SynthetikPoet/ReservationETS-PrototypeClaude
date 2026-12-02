import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";

import { PageSkeleton } from "@/components/PageSkeleton";
import { FloorView } from "@/components/views/FloorView";
import { CAMPUS, findBuilding, findFloor } from "@/domain/campus";

/**
 * Prerenders every floor of every building.
 * @returns One entry per floor.
 */
export function generateStaticParams(): { buildingId: string; floor: string }[] {
    return CAMPUS.buildings.flatMap((building) =>
        building.floors.map((floor) => ({ buildingId: building.id, floor: String(floor.floor) })),
    );
}

/**
 * Names the page after the floor.
 * @param props The route params.
 * @returns The page metadata.
 */
export async function generateMetadata({
    params,
}: PageProps<"/pavillon/[buildingId]/etage/[floor]">): Promise<Metadata> {
    const { buildingId, floor } = await params;
    const building = findBuilding(CAMPUS, buildingId);
    const found = building === null ? null : findFloor(building, Number(floor));
    return { title: building === null || found === null ? "Étage introuvable" : `${building.name}, ${found.label}` };
}

/**
 * Reads the URL parameters and renders the view, or the 404 page for an unknown id.
 * @param props The route params.
 * @returns The view.
 */
async function FloorPageContent({ params }: PageProps<"/pavillon/[buildingId]/etage/[floor]">) {
    const { buildingId, floor } = await params;
    const building = findBuilding(CAMPUS, buildingId);
    if (building === null || findFloor(building, Number(floor)) === null) notFound();

    return <FloorView buildingId={buildingId} floorNumber={Number(floor)} />;
}

/**
 * Floor page (Étage). The URL is read inside Suspense, so the page shell renders instantly.
 * @param props The route params.
 * @returns The page.
 */
export default function FloorPage(props: PageProps<"/pavillon/[buildingId]/etage/[floor]">) {
    return (
        <Suspense fallback={<PageSkeleton />}>
            <FloorPageContent {...props} />
        </Suspense>
    );
}
