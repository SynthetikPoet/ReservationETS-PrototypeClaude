// Generates shared/campus.json, the fake campus data used by both the Web and Android prototypes.
// The random generator is seeded, so running this again gives the same file.
// Usage: node shared/generate-campus.mjs

import { writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const SEED = 20261201;
const OPEN_TIME = "07:00";
const CLOSE_TIME = "23:00";

// mulberry32: tiny seeded PRNG, good enough for fake data.
let state = SEED;
function random() {
    state = (state + 0x6d2b79f5) | 0;
    let t = Math.imul(state ^ (state >>> 15), 1 | state);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
}

function randomInt(min, max) {
    return min + Math.floor(random() * (max - min + 1));
}

function pick(list) {
    return list[Math.floor(random() * list.length)];
}

const BUILDINGS = [
    { id: "A", name: "Pavillon A", shortName: "A", entrance: "Entrée principale, 1100 rue Notre-Dame Ouest", map: { x: 20, y: 55 }, floors: [1, 2, 3, 4], load: 0.75 },
    { id: "B", name: "Pavillon B", shortName: "B", entrance: "Entrée rue Notre-Dame, face à la place de l'ÉTS", map: { x: 45, y: 35 }, floors: [1, 2, 3, 4, 5], load: 0.55 },
    { id: "D", name: "Pavillon D", shortName: "D", entrance: "Entrée rue Peel", map: { x: 70, y: 25 }, floors: [1, 2, 3, 4], load: 0.35 },
    { id: "E", name: "Pavillon E", shortName: "E", entrance: "Entrée rue William", map: { x: 75, y: 65 }, floors: [1, 2, 3], load: 0.6 },
    { id: "F", name: "Pavillon F", shortName: "F", entrance: "Entrée rue Murray", map: { x: 50, y: 80 }, floors: [1, 2, 3, 4], load: 0.9 },
    { id: "BIB", name: "Bibliothèque", shortName: "Bibl.", entrance: "Pavillon A, 1er étage, porte vitrée à gauche de l'accueil", map: { x: 22, y: 30 }, floors: [1, 2], load: 0.85 },
];

const COURSES = ["LOG100", "LOG121", "LOG210", "LOG240", "GTI320", "MAT165", "MAT210", "PHY332", "CTN100", "GPA210", "ELE140", "MEC111", "ING150", "ATE100"];
const CLASS_TYPES = ["Cours", "Cours", "Laboratoire", "Travaux pratiques", "Examen"];
const START_HOURS = [8, 9, 10, 13, 14, 15, 18];

const ROOM_KINDS = {
    classroom: { label: "Salle de cours", capacity: [30, 60], outlets: [8, 24] },
    study: { label: "Salle d'étude", capacity: [4, 12], outlets: [4, 10] },
    team: { label: "Salle de travail d'équipe", capacity: [6, 10], outlets: [4, 8] },
    open: { label: "Espace ouvert", capacity: [20, 40], outlets: [10, 30] },
    lab: { label: "Laboratoire informatique", capacity: [20, 35], outlets: [20, 35] },
};

const FEATURES = ["Tableau blanc", "Écran / projecteur", "Fenêtres", "Vue sur la ville", "Climatisation", "Accès fauteuil roulant"];

function pad(value) {
    return String(value).padStart(2, "0");
}

function time(hour, minute) {
    return `${pad(hour)}:${pad(minute)}`;
}

function kindsForFloor(buildingId, floor) {
    if (buildingId === "BIB") {
        return ["open", "team", "team", "team", "study", "open"];
    }
    if (buildingId === "F" && floor === 4) {
        // the 4th floor of F is study rooms, first come first served (user 4).
        return ["study", "study", "study", "study", "study"];
    }
    if (floor === 1) {
        return ["classroom", "classroom", "lab", "open"];
    }
    return ["classroom", "classroom", "study", "team", pick(["lab", "classroom", "study"])];
}

function makeSchedule(kind) {
    if (kind !== "classroom" && kind !== "lab") {
        return [];
    }
    const schedule = [];
    for (let day = 1; day <= 5; day++) {
        const blocks = randomInt(1, 3);
        const used = new Set();
        for (let i = 0; i < blocks; i++) {
            const startHour = pick(START_HOURS);
            if (used.has(startHour)) {
                continue;
            }
            used.add(startHour);
            const lengthHours = pick([2, 3]);
            schedule.push({
                day,
                start: time(startHour, 30),
                end: time(startHour + lengthHours, 0),
                course: pick(COURSES),
                type: pick(CLASS_TYPES),
                enrolled: 0, // filled below from capacity
            });
        }
    }
    schedule.sort((a, b) => a.day - b.day || a.start.localeCompare(b.start));
    return schedule;
}

const buildings = [];
const rooms = [];

for (const b of BUILDINGS) {
    const floors = [];
    for (const floor of b.floors) {
        const kinds = kindsForFloor(b.id, floor);
        const roomIds = [];
        // rooms are laid out along one corridor: half on top, half on the bottom of the plan.
        const perRow = Math.ceil(kinds.length / 2);
        const width = Math.floor(90 / perRow);
        kinds.forEach((kind, index) => {
            const spec = ROOM_KINDS[kind];
            const number = b.id === "BIB" ? `${floor}${pad(index + 1)}` : `${floor}${pad(randomInt(1, 9))}${index}`;
            const id = `${b.id}-${number}`;
            const capacityMax = randomInt(spec.capacity[0], spec.capacity[1]);
            const capacityMin = kind === "team" ? 3 : kind === "study" ? 1 : 1;
            // busy pavilions have more people in them.
            const occupancy = Math.min(1, Math.max(0, b.load + (random() - 0.5) * 0.6));
            const occupants = Math.round(capacityMax * occupancy);
            const quietBase = kind === "study" || b.id === "BIB" ? 32 : 40;
            const noiseDb = Math.round(quietBase + occupancy * 25 + random() * 8);
            const outlets = randomInt(spec.outlets[0], spec.outlets[1]);
            const outletsUsed = Math.min(outlets, Math.round(occupants * (0.4 + random() * 0.4)));
            const schedule = makeSchedule(kind);
            for (const entry of schedule) {
                entry.enrolled = randomInt(Math.round(capacityMax * 0.5), capacityMax);
            }
            const top = index < perRow;
            const column = top ? index : index - perRow;
            rooms.push({
                id,
                buildingId: b.id,
                floor,
                number,
                kind,
                kindLabel: spec.label,
                capacityMin,
                capacityMax,
                occupants,
                noiseDb,
                outlets,
                outletsFree: outlets - outletsUsed,
                reservable: kind === "team" || (b.id === "E" && kind !== "open") || (kind === "study" && !(b.id === "F" && floor === 4)),
                features: FEATURES.filter(() => random() < 0.35),
                plan: { x: 5 + column * width, y: top ? 5 : 60, w: width - 4, h: 35 },
                schedule,
            });
            roomIds.push(id);
        });
        floors.push({
            floor,
            label: floor === 1 ? "1er étage" : `${floor}e étage`,
            // the corridor runs through the middle of the plan; the elevator is on its left end.
            elevator: { x: 0, y: 45, w: 5, h: 10 },
            corridor: { x: 0, y: 42, w: 100, h: 16 },
            roomIds,
        });
    }
    buildings.push({
        id: b.id,
        name: b.name,
        shortName: b.shortName,
        entrance: b.entrance,
        map: b.map,
        open: OPEN_TIME,
        close: CLOSE_TIME,
        floors,
    });
}

const alerts = [
    {
        id: "AL-1",
        severity: "critical",
        title: "Exercice d'évacuation",
        message: "Exercice d'incendie au pavillon D entre 13 h 00 et 13 h 30. Les salles du pavillon D ne sont pas disponibles pendant l'exercice.",
        buildingId: "D",
        floor: null,
        start: "13:00",
        end: "13:30",
    },
    {
        id: "AL-2",
        severity: "warning",
        title: "Manifestation étudiante",
        message: "Rassemblement devant l'entrée rue Notre-Dame. Utilisez l'entrée rue Peel pour le pavillon B.",
        buildingId: "B",
        floor: null,
        start: "11:00",
        end: "15:00",
    },
    {
        id: "AL-3",
        severity: "info",
        title: "Étage fermé pour travaux",
        message: "Le 3e étage du pavillon E est fermé pour l'entretien des luminaires jusqu'à 17 h 00.",
        buildingId: "E",
        floor: 3,
        start: "07:00",
        end: "17:00",
    },
];

const campus = {
    generatedWith: `shared/generate-campus.mjs (seed ${SEED})`,
    rules: {
        crowding: { greenBelow: 0.5, yellowBelow: 0.8 },
        noise: { silentBelowDb: 40, quietBelowDb: 50, moderateBelowDb: 60 },
        reservation: { minMinutes: 30, maxMinutes: 240, stepMinutes: 30 },
        shortStayWarningMinutes: 30,
        defaultTeamSize: 4,
        liveRefreshSeconds: 30,
    },
    buildings,
    rooms,
    alerts,
};

const output = join(dirname(fileURLToPath(import.meta.url)), "campus.json");
writeFileSync(output, JSON.stringify(campus, null, 2) + "\n", "utf8");
console.log(`wrote ${rooms.length} rooms in ${buildings.length} buildings to ${output}`);
