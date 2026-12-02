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
 * Shows the plan, drawn like an architectural drawing: ink walls, availability fill, hatching for
 * rooms that are busy with a class or closed by an alert, and a route-colored outline for the room
 * being looked at. Strokes keep a constant pixel width (non-scaling) so they stay crisp at any size.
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

    // the highlighted room is drawn last so its outline is never covered by a neighbour
    const ordered = [...statuses].sort(
        (first, second) => Number(first.room.id === highlightRoomId) - Number(second.room.id === highlightRoomId),
    );

    return (
        <figure className="overflow-hidden rounded-sm border-[1.5px] border-ink bg-surface">
            <svg
                viewBox={`-3 -3 ${PLAN_WIDTH + 6} ${PLAN_HEIGHT + 6}`}
                className="block h-auto w-full"
                role="group"
                aria-label={title}
            >
                <defs>
                    <pattern
                        id="plan-hatch-class"
                        width="3.2"
                        height="3.2"
                        patternUnits="userSpaceOnUse"
                        patternTransform="rotate(45)"
                    >
                        <rect width="3.2" height="3.2" className="fill-surface" />
                        <line x1="0" y1="0" x2="0" y2="3.2" className="stroke-ink-soft" strokeWidth="0.7" />
                    </pattern>
                    <pattern
                        id="plan-hatch-alert"
                        width="3.2"
                        height="3.2"
                        patternUnits="userSpaceOnUse"
                        patternTransform="rotate(-45)"
                    >
                        <rect width="3.2" height="3.2" className="fill-busy/35" />
                        <line x1="0" y1="0" x2="0" y2="3.2" className="stroke-ink" strokeWidth="0.8" />
                    </pattern>
                </defs>

                <rect x={-3} y={-3} width={PLAN_WIDTH + 6} height={PLAN_HEIGHT + 6} className="fill-paper" />
                {/* outer wall */}
                <rect
                    x={0}
                    y={0}
                    width={PLAN_WIDTH}
                    height={PLAN_HEIGHT}
                    className="fill-surface stroke-ink"
                    strokeWidth={3}
                    vectorEffect="non-scaling-stroke"
                />
                <rect
                    {...corridor}
                    className="fill-paper stroke-rule"
                    strokeWidth={1}
                    vectorEffect="non-scaling-stroke"
                />
                <text
                    x={corridor.x + corridor.width - 3}
                    y={corridor.y + corridor.height / 2}
                    textAnchor="end"
                    dominantBaseline="central"
                    className="fill-ink-soft"
                    fontSize={3.6}
                >
                    Corridor
                </text>
                <rect {...elevator} className="fill-ink" />
                <text
                    x={elevator.x + elevator.width / 2}
                    y={elevator.y + elevator.height / 2}
                    textAnchor="middle"
                    dominantBaseline="central"
                    className="fill-surface font-display font-bold"
                    fontSize={3.2}
                >
                    Asc.
                </text>

                {ordered.map((status) => {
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
                                  "cursor-pointer outline-none hover:opacity-80 [&:focus-visible>rect]:stroke-route [&:focus-visible>rect]:stroke-[4px]",
                          }
                        : {};
                    const caption =
                        display.state === "free" || display.state === "short"
                            ? `${status.freeSeats} pl. libre${status.freeSeats > 1 ? "s" : ""}`
                            : display.label;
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
                                className={`${display.planFill} ${isHighlighted ? "stroke-route" : display.planStroke}`}
                                strokeWidth={isHighlighted ? 4 : 1.5}
                                vectorEffect="non-scaling-stroke"
                            />
                            <text
                                x={box.x + box.width / 2}
                                y={box.y + box.height / 2 - 2}
                                textAnchor="middle"
                                className="fill-ink stroke-surface font-display font-bold [paint-order:stroke]"
                                fontSize={9}
                                strokeWidth={1.6}
                                strokeLinejoin="round"
                            >
                                {status.room.number}
                            </text>
                            <text
                                x={box.x + box.width / 2}
                                y={box.y + box.height / 2 + 5.5}
                                textAnchor="middle"
                                className="fill-ink stroke-surface [paint-order:stroke]"
                                fontSize={3.8}
                                strokeWidth={1.2}
                                strokeLinejoin="round"
                            >
                                {caption}
                            </text>
                        </g>
                    );
                })}

                {route !== null && route.length > 1 && (
                    <g aria-hidden="true">
                        <polyline
                            points={route.map((point) => `${point.x * X_SCALE},${point.y}`).join(" ")}
                            fill="none"
                            className="stroke-route"
                            strokeWidth={4}
                            strokeLinecap="round"
                            strokeLinejoin="round"
                            vectorEffect="non-scaling-stroke"
                        />
                        <circle cx={route[0].x * X_SCALE} cy={route[0].y} r={2.2} className="fill-route" />
                        <circle
                            cx={route[route.length - 1].x * X_SCALE}
                            cy={route[route.length - 1].y}
                            r={2.8}
                            className="fill-surface stroke-route"
                            strokeWidth={3.5}
                            vectorEffect="non-scaling-stroke"
                        />
                    </g>
                )}
            </svg>
            <figcaption className="flex flex-wrap gap-x-4 gap-y-1.5 border-t border-rule px-3 py-2.5 text-sm text-ink-soft">
                <LegendSwatch className="bg-calm/30" label="Libre" />
                <LegendSwatch
                    className="bg-busy/40"
                    label={`Libre moins de ${CAMPUS.rules.shortStayWarningMinutes} min`}
                />
                <LegendSwatch hatch="text-ink-soft" label="Cours en cours" />
                <LegendSwatch className="bg-full/35" label="Complète" />
                <LegendSwatch hatch="bg-busy/35 text-ink" label="Fermée (alerte)" />
                {route !== null && (
                    <span className="inline-flex items-center gap-1.5">
                        <span aria-hidden="true" className="h-0 w-5 border-t-[3px] border-route" />
                        Trajet depuis l&apos;ascenseur
                    </span>
                )}
            </figcaption>
        </figure>
    );
}

/**
 * Shows one legend entry, a small plan-like square.
 * @param props The fill classes (or hatching classes) and the label.
 * @returns The entry.
 */
function LegendSwatch({
    className = "",
    hatch = null,
    label,
}: {
    className?: string;
    hatch?: string | null;
    label: string;
}) {
    return (
        <span className="inline-flex items-center gap-1.5">
            <span
                aria-hidden="true"
                className={`size-3.5 rounded-[2px] border-[1.5px] border-ink ${hatch ?? ""} ${className}`}
                style={
                    hatch === null
                        ? undefined
                        : {
                              backgroundImage:
                                  "repeating-linear-gradient(45deg, currentColor 0 1px, transparent 1px 4px)",
                          }
                }
            />
            {label}
        </span>
    );
}
