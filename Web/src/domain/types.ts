/**
 * Responsibility: describe the shape of the campus data (shared/campus.json) and of the live state
 * derived from it.
 *
 * Times in the file are "HH:mm" strings; the domain converts them to minutes since midnight.
 * Throughout the domain, "nothing" is always `null`, never `undefined`, an empty string or -1.
 * @module
 */

/** A rectangle on a 0–100 × 0–100 plan. */
export interface Rect {
    x: number;
    y: number;
    w: number;
    h: number;
}

/** One class booked in a room. `day` 1 = Monday … 5 = Friday. */
export interface ScheduleEntry {
    day: number;
    start: string;
    end: string;
    course: string;
    type: string;
    enrolled: number;
}

/** A floor of a building, with the shapes needed to draw its plan. */
export interface Floor {
    floor: number;
    label: string;
    elevator: Rect;
    corridor: Rect;
    roomIds: string[];
}

/** A campus building. */
export interface Building {
    id: string;
    name: string;
    shortName: string;
    entrance: string;
    map: { x: number; y: number };
    open: string;
    close: string;
    floors: Floor[];
}

/** A room as stored in the file, before any live drift. */
export interface Room {
    id: string;
    buildingId: string;
    floor: number;
    number: string;
    kind: string;
    kindLabel: string;
    capacityMin: number;
    capacityMax: number;
    occupants: number;
    noiseDb: number;
    outlets: number;
    outletsFree: number;
    reservable: boolean;
    features: string[];
    plan: Rect;
    schedule: ScheduleEntry[];
}

/** Severity of an alert, from least to most serious. */
export type AlertSeverity = "info" | "warning" | "critical";

/** A campus alert. `floor` is `null` when the whole building is affected. */
export interface CampusAlert {
    id: string;
    severity: AlertSeverity;
    title: string;
    message: string;
    buildingId: string;
    floor: number | null;
    start: string;
    end: string;
}

/** Every threshold of the app. Nothing in the domain hard-codes these values. */
export interface Rules {
    crowding: { greenBelow: number; yellowBelow: number };
    noise: { silentBelowDb: number; quietBelowDb: number; moderateBelowDb: number };
    reservation: { minMinutes: number; maxMinutes: number; stepMinutes: number };
    shortStayWarningMinutes: number;
    defaultTeamSize: number;
    liveRefreshSeconds: number;
}

/** The whole data file. */
export interface Campus {
    generatedWith: string;
    rules: Rules;
    buildings: Building[];
    rooms: Room[];
    alerts: CampusAlert[];
}

/**
 * The simulated clock. `minutes` is minutes since midnight (may be fractional), `day` is 1 = Monday …
 * 7 = Sunday, `dateKey` is the simulated date as "YYYY-MM-DD".
 */
export interface SimClock {
    day: number;
    minutes: number;
    dateKey: string;
    isDemo: boolean;
}

/** Live values that drift over time, keyed by room id. */
export interface LiveState {
    occupants: Record<string, number>;
    noiseDb: Record<string, number>;
    /** Real time (epoch ms) of the last update, shown as "Mis à jour à …". */
    updatedAt: number;
}
