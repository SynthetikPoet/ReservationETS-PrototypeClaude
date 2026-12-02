/**
 * Responsibility: map a room's status to what the UI shows for it (label, icon, colors), the same on
 * the floor plan, in lists and on the room page.
 * @module
 */

import { BookOpen, CircleCheck, Hourglass, Lock, TriangleAlert, Users, type LucideIcon } from "lucide-react";

import type { RoomStatus } from "@/domain/availability";
import { CAMPUS } from "@/domain/campus";
import { formatClock, parseTime } from "@/domain/time";

/** The visible states of a room. */
export type RoomDisplayState = "free" | "short" | "class" | "full" | "alert" | "closed";

/** How a state looks. */
export interface RoomDisplay {
    state: RoomDisplayState;
    label: string;
    Icon: LucideIcon;
    /** Classes for a pill: text + background. */
    pill: string;
    /** SVG fill and stroke classes for the plan. */
    planFill: string;
    planStroke: string;
}

/*
 * Plan fills use the token colors with an opacity so they follow the light and dark themes. Classes
 * and alerts use the hatching patterns declared in FloorPlan.
 */
const DISPLAYS: Readonly<Record<RoomDisplayState, Omit<RoomDisplay, "state">>> = {
    free: {
        label: "Libre",
        Icon: CircleCheck,
        pill: "border-calm bg-calm/15 text-ink",
        planFill: "fill-calm/30",
        planStroke: "stroke-ink",
    },
    short: {
        label: `Libre, moins de ${CAMPUS.rules.shortStayWarningMinutes} min`,
        Icon: Hourglass,
        pill: "border-busy bg-busy/20 text-ink",
        planFill: "fill-busy/40",
        planStroke: "stroke-ink",
    },
    class: {
        label: "Cours en cours",
        Icon: BookOpen,
        pill: "border-ink-soft bg-rule/40 text-ink",
        planFill: "fill-[url(#plan-hatch-class)]",
        planStroke: "stroke-ink",
    },
    full: {
        label: "Complète",
        Icon: Users,
        pill: "border-full bg-full/15 text-ink",
        planFill: "fill-full/35",
        planStroke: "stroke-ink",
    },
    alert: {
        label: "Fermée (alerte)",
        Icon: TriangleAlert,
        pill: "border-busy bg-busy/20 text-ink",
        planFill: "fill-[url(#plan-hatch-alert)]",
        planStroke: "stroke-ink",
    },
    closed: {
        label: "Pavillon fermé",
        Icon: Lock,
        pill: "border-ink-soft bg-rule/40 text-ink",
        planFill: "fill-rule/50",
        planStroke: "stroke-ink",
    },
};

/**
 * Picks the display of a room.
 * @param status The room's status.
 * @returns How to show it.
 */
export function roomDisplay(status: RoomStatus): RoomDisplay {
    let state: RoomDisplayState = "free";
    if (status.unavailableReason !== null) state = status.unavailableReason;
    else if (status.isShortStay) state = "short";

    return { state, ...DISPLAYS[state] };
}

/**
 * Shows the state as an icon + label pill.
 * @param props The room's status.
 * @returns The pill.
 */
export function RoomStatePill({ status }: { status: RoomStatus }) {
    const display = roomDisplay(status);
    return (
        <span
            className={`inline-flex items-center gap-1.5 rounded-full border-[1.5px] px-2.5 py-1 text-sm font-semibold ${display.pill}`}
        >
            <display.Icon aria-hidden="true" className="size-4" />
            {display.label}
        </span>
    );
}

/**
 * Explains in one sentence why a room is not available.
 * @param status The room's status.
 * @returns The explanation.
 */
export function unavailableSentence(status: RoomStatus): string {
    if (status.classInProgress !== null) {
        const entry = status.classInProgress;
        return `${entry.type} de ${entry.course} jusqu'à ${formatClock(parseTime(entry.end))}.`;
    }
    if (status.blockingAlert !== null) {
        return `${status.blockingAlert.title} jusqu'à ${formatClock(parseTime(status.blockingAlert.end))}.`;
    }
    if (status.unavailableReason === "full") return "Toutes les places sont prises en ce moment.";

    return "Le pavillon est fermé en ce moment.";
}
