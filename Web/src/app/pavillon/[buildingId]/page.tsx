import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";

import { PageSkeleton } from "@/components/PageSkeleton";
import { BuildingView } from "@/components/views/BuildingView";
import { CAMPUS, findBuilding } from "@/domain/campus";

/**
 * Prerenders every building.
 * @returns One entry per building.
 */
export function generateStaticParams(): { buildingId: string }[] {
    return CAMPUS.buildings.map((building) => ({ buildingId: building.id }));
}

/**
 * Names the page after the building.
 * @param props The route params.
 * @returns The page metadata.
 */
export async function generateMetadata({ params }: PageProps<"/pavillon/[buildingId]">): Promise<Metadata> {
    const { buildingId } = await params;
    return { title: findBuilding(CAMPUS, buildingId)?.name ?? "Pavillon introuvable" };
}

/**
 * Reads the URL parameters and renders the view, or the 404 page for an unknown id.
 * @param props The route params.
 * @returns The view.
 */
async function BuildingPageContent({ params }: PageProps<"/pavillon/[buildingId]">) {
    const { buildingId } = await params;
    if (findBuilding(CAMPUS, buildingId) === null) notFound();

    return <BuildingView buildingId={buildingId} />;
}

/**
 * Building page (Pavillon). The URL is read inside Suspense, so the page shell renders instantly.
 * @param props The route params.
 * @returns The page.
 */
export default function BuildingPage(props: PageProps<"/pavillon/[buildingId]">) {
    return (
        <Suspense fallback={<PageSkeleton />}>
            <BuildingPageContent {...props} />
        </Suspense>
    );
}
