/**
 * Responsibility: one room in a list: its plaque, state, seats, noise and how long it stays free.
 * @module
 */

import { ChevronRight, Plug, Users, Volume1 } from "lucide-react";
import Link from "next/link";

import { roomHref } from "@/components/crumbs";
import { RoomStatePill } from "@/components/roomDisplay";
import type { RoomStatus } from "@/domain/availability";
import { CAMPUS, findBuilding, floorLabelOf } from "@/domain/campus";
import { NOISE_LABELS } from "@/domain/noise";
import { formatClock } from "@/domain/time";

/**
 * Shows a room as a link row.
 * @param props The room's status, and whether to show its building and floor (for mixed lists).
 * @returns The list item.
 */
export function RoomListItem({ status, showPlace = false }: { status: RoomStatus; showPlace?: boolean }) {
    const room = status.room;
    return (
        <li>
            <Link
                href={roomHref(room)}
                className="group flex items-center gap-3 rounded-xl border border-line bg-surface p-3 hover:border-action sm:gap-4"
            >
                <span className="flex w-20 shrink-0 flex-col items-center justify-center rounded-lg bg-ink py-2 text-white">
                    <span className="text-xs leading-none text-white/70">{room.buildingId}</span>
                    <span className="text-2xl leading-tight font-extrabold [font-stretch:75%]">{room.number}</span>
                </span>
                <span className="min-w-0 flex-1">
                    <span className="flex flex-wrap items-center gap-x-2 gap-y-1">
                        <span className="font-semibold">{room.kindLabel}</span>
                        {showPlace && (
                            <span className="text-sm text-muted">
                                {findBuilding(CAMPUS, room.buildingId)?.name}, {floorLabelOf(CAMPUS, room)}
                            </span>
                        )}
                    </span>
                    <span className="mt-1 flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-muted">
                        <span className="inline-flex items-center gap-1">
                            <Users aria-hidden="true" className="size-4" />
                            {status.freeSeats} {status.freeSeats > 1 ? "places libres" : "place libre"} sur{" "}
                            {room.capacityMax}
                        </span>
                        <span className="inline-flex items-center gap-1">
                            <Volume1 aria-hidden="true" className="size-4" />
                            {NOISE_LABELS[status.noiseLevel]}
                        </span>
                        <span className="inline-flex items-center gap-1">
                            <Plug aria-hidden="true" className="size-4" />
                            {room.outletsFree} {room.outletsFree > 1 ? "prises libres" : "prise libre"}
                        </span>
                    </span>
                    <span className="mt-2 flex flex-wrap items-center gap-2">
                        <RoomStatePill status={status} />
                        {status.freeUntil !== null && (
                            <span className="text-sm text-muted">jusqu&apos;à {formatClock(status.freeUntil)}</span>
                        )}
                    </span>
                </span>
                <ChevronRight aria-hidden="true" className="size-5 shrink-0 text-muted group-hover:text-action" />
            </Link>
        </li>
    );
}
