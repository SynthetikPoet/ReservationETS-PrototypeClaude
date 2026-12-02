"use client";

/**
 * Responsibility: draw a floor's schematic plan from the `plan` rectangles, rooms colored by state,
 * with an optional highlighted room and walking route.
 * @module
 */

import { useRouter } from "next/navigation";
import type { KeyboardEvent } from "react";

import { roomHref } from "@/components/crumbs";
import { roomDisplay } from "@/components/roomDisplay";
import type { RoomStatus } from "@/domain/availability";
import { CAMPUS } from "@/domain/campus";
import type { PlanPoint } from "@/domain/itinerary";
import type { Floor, Rect } from "@/domain/types";

/** The data plan is 100 × 100; floors are wider than deep, so x is stretched for a natural shape. */
const X_SCALE = 1.6;
const PLAN_WIDTH = 100 * X_SCALE;
const PLAN_HEIGHT = 100;
const ROOM_INSET = 0.6;

/**
 * Scales a data rectangle to SVG coordinates.
 * @param rect The rectangle on the 0–100 plan.
 * @returns The SVG attributes.
 */
function toSvg(rect: Rect): { x: number; y: number; width: number; height: number } {
    return { x: rect.x * X_SCALE, y: rect.y, width: rect.w * X_SCALE, height: rect.h };
}

/** Props of the plan. `highlightRoomId` and `route` are null when nothing is highlighted. */
interface FloorPlanProps {
    floor: Floor;
    statuses: readonly RoomStatus[];
    highlightRoomId: string | null;
    route: readonly PlanPoint[] | null;
    /** Rooms open their page when clicked; off on the route page so the plan stays a picture. */
    isInteractive: boolean;
    title: string;
}

/**
 * Shows the plan.
 * @param props See FloorPlanProps.
 * @returns The SVG figure.
 */
export function FloorPlan({ floor, statuses, highlightRoomId, route, isInteractive, title }: FloorPlanProps) {
    const router = useRouter();
    const corridor = toSvg(floor.corridor);
    const elevator = toSvg(floor.elevator);

    const openRoom = (status: RoomStatus): void => router.push(roomHref(status.room));
    const onKey = (event: KeyboardEvent<SVGGElement>, status: RoomStatus): void => {
        if (event.key !== "Enter" && event.key !== " ") return;

        event.preventDefault();
        openRoom(status);
    };

    return (
        <figure className="overflow-hidden rounded-xl border border-line bg-surface">
            <svg
                viewBox={`-2 -2 ${PLAN_WIDTH + 4} ${PLAN_HEIGHT + 4}`}
                className="block h-auto w-full"
                role="group"
                aria-label={title}
            >
                <defs>
                    <pattern
                        id="hatch"
                        width="4"
                        height="4"
                        patternUnits="userSpaceOnUse"
                        patternTransform="rotate(45)"
                    >
                        <rect width="4" height="4" className="fill-moderate-soft" />
                        <line x1="0" y1="0" x2="0" y2="4" className="stroke-moderate-mark" strokeWidth="1.6" />
                    </pattern>
                </defs>

                <rect x={-1} y={-1} width={PLAN_WIDTH + 2} height={PLAN_HEIGHT + 2} rx={2} className="fill-paper" />
                <rect {...corridor} className="fill-white" />
                <text
                    x={corridor.x + corridor.width - 3}
                    y={corridor.y + corridor.height / 2}
                    textAnchor="end"
                    dominantBaseline="central"
                    className="fill-muted"
                    fontSize={3.6}
                >
                    Corridor
                </text>
                <rect {...elevator} rx={0.8} className="fill-ink" />
                <text
                    x={elevator.x + elevator.width / 2}
                    y={elevator.y + elevator.height / 2}
                    textAnchor="middle"
                    dominantBaseline="central"
                    className="fill-white font-bold"
                    fontSize={2.8}
                >
                    Asc.
                </text>

                {statuses.map((status) => {
                    const display = roomDisplay(status);
                    const box = toSvg(status.room.plan);
                    const isHighlighted = status.room.id === highlightRoomId;
                    const interaction = isInteractive
                        ? {
                              role: "link",
                              tabIndex: 0,
                              onClick: () => openRoom(status),
                              onKeyDown: (event: KeyboardEvent<SVGGElement>) => onKey(event, status),
                              className:
                                  "cursor-pointer outline-none [&:focus-visible>rect]:stroke-action [&:focus-visible>rect]:stroke-[1.2] hover:opacity-85",
                          }
                        : {};
                    return (
                        <g
                            key={status.room.id}
                            aria-label={`Salle ${status.room.id} : ${display.label}, ${status.freeSeats} places libres`}
                            {...interaction}
                        >
                            <rect
                                x={box.x + ROOM_INSET}
                                y={box.y + ROOM_INSET}
                                width={box.width - ROOM_INSET * 2}
                                height={box.height - ROOM_INSET * 2}
                                rx={1.5}
                                className={`${display.planFill} ${isHighlighted ? "stroke-action" : display.planStroke}`}
                                strokeWidth={isHighlighted ? 1.4 : 0.5}
                            />
                            <text
                                x={box.x + box.width / 2}
                                y={box.y + box.height / 2 - 3}
                                textAnchor="middle"
                                className="fill-ink font-extrabold [font-stretch:75%]"
                                fontSize={7.5}
                            >
                                {status.room.number}
                            </text>
                            <text
                                x={box.x + box.width / 2}
                                y={box.y + box.height / 2 + 5}
                                textAnchor="middle"
                                className="fill-ink"
                                fontSize={4.2}
                            >
                                {display.state === "free" || display.state === "short"
                                    ? `${status.freeSeats} pl. libre${status.freeSeats > 1 ? "s" : ""}`
                                    : display.label}
                            </text>
                        </g>
                    );
                })}

                {route !== null && route.length > 1 && (
                    <g aria-hidden="true">
                        <polyline
                            points={route.map((point) => `${point.x * X_SCALE},${point.y}`).join(" ")}
                            fill="none"
                            className="stroke-action route-line"
                            strokeWidth={1.8}
                            strokeLinecap="round"
                            strokeLinejoin="round"
                        />
                        <circle cx={route[0].x * X_SCALE} cy={route[0].y} r={1.6} className="fill-action" />
                        <circle
                            cx={route[route.length - 1].x * X_SCALE}
                            cy={route[route.length - 1].y}
                            r={2.4}
                            className="fill-white stroke-action"
                            strokeWidth={1.4}
                        />
                    </g>
                )}
            </svg>
            <figcaption className="flex flex-wrap gap-x-4 gap-y-1 border-t border-line px-3 py-2 text-xs text-muted">
                <LegendSwatch className="bg-calm-soft border-calm" label="Libre" />
                <LegendSwatch
                    className="bg-moderate-soft border-moderate-mark"
                    label={`Libre moins de ${CAMPUS.rules.shortStayWarningMinutes} min`}
                />
                <LegendSwatch className="bg-closed-soft border-closed" label="Cours en cours" />
                <LegendSwatch className="bg-full-soft border-full" label="Complète" />
                <LegendSwatch className="hatch bg-moderate-soft border-moderate-mark" label="Fermée (alerte)" />
                {route !== null && (
                    <span className="inline-flex items-center gap-1.5">
                        <span aria-hidden="true" className="h-0 w-5 border-t-2 border-dashed border-action" />
                        Trajet depuis l&apos;ascenseur
                    </span>
                )}
            </figcaption>
        </figure>
    );
}

/**
 * Shows one legend entry.
 * @param props The swatch classes and the label.
 * @returns The entry.
 */
function LegendSwatch({ className, label }: { className: string; label: string }) {
    return (
        <span className="inline-flex items-center gap-1.5">
            <span aria-hidden="true" className={`size-3 rounded-sm border ${className}`} />
            {label}
        </span>
    );
}
