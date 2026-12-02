import { describe, expect, it } from "vitest";

import { CAMPUS } from "@/domain/campus";
import { buildItinerary } from "@/domain/itinerary";
import { createLiveState, driftLiveState } from "@/domain/live";
import { searchCampus } from "@/domain/search";
import { formatClock, formatDuration } from "@/domain/time";
import { makeBuilding, makeCampus, makeRoom } from "@/domain/testing/fixtures";

describe("time formatting", () => {
    it("usesFrenchStyle", () => {
        expect(formatClock(15 * 60 + 30)).toBe("15 h 30");
        expect(formatClock(9 * 60 + 5)).toBe("9 h 05");
        expect(formatDuration(118)).toBe("1 h 58");
        expect(formatDuration(120)).toBe("2 h");
        expect(formatDuration(45)).toBe("45 min");
    });
});

describe("search", () => {
    const sample = CAMPUS.rooms[0];

    it("findsARoomByFullIdOrNumber", () => {
        expect(searchCampus(CAMPUS, sample.id)[0]).toMatchObject({ kind: "room", room: { id: sample.id } });
        expect(searchCampus(CAMPUS, sample.id.toLowerCase().replace("-", " "))[0]).toMatchObject({
            room: { id: sample.id },
        });
        expect(searchCampus(CAMPUS, sample.number)[0]).toMatchObject({ room: { id: sample.id } });
    });

    it("findsTheLibraryWithoutAccents", () => {
        expect(searchCampus(CAMPUS, "bibliotheque")[0]).toMatchObject({ kind: "building", building: { id: "BIB" } });
    });

    it("returnsNothingForABlankQuery", () => {
        expect(searchCampus(CAMPUS, "   ")).toEqual([]);
    });
});

describe("itinerary", () => {
    it("putsTopRoomsOnTheLeftAndCountsDoors", () => {
        const first = makeRoom({ id: "B-2001", plan: { x: 5, y: 5, w: 26, h: 35 } });
        const second = makeRoom({ id: "B-2002", plan: { x: 35, y: 5, w: 26, h: 35 } });
        const bottom = makeRoom({ id: "B-2003", plan: { x: 5, y: 60, w: 26, h: 35 } });
        const campus = makeCampus([first, second, bottom]);
        const building = makeBuilding([first, second, bottom]);

        const toSecond = buildItinerary(campus, building, building.floors[0], second);
        expect(toSecond.side).toBe("left");
        expect(toSecond.doorIndex).toBe(2);
        expect(toSecond.steps[0]).toContain("Entrée rue Peel");
        expect(toSecond.path.at(-1)).toEqual({ x: 48, y: 40 });

        expect(buildItinerary(campus, building, building.floors[0], bottom).side).toBe("right");
    });
});

describe("live drift", () => {
    it("staysWithinZeroAndCapacity", () => {
        const room = makeRoom({ occupants: 8, capacityMax: 8, noiseDb: 50 });
        const campus = makeCampus([room]);
        const alwaysUp = (): number => 0.99;

        const next = driftLiveState(createLiveState(campus, 0), campus, alwaysUp, 1);
        expect(next.occupants[room.id]).toBe(8);
        expect(next.updatedAt).toBe(1);
    });

    it("movesNoiseByAboutOneAndAHalfDbPerPerson", () => {
        const room = makeRoom({ occupants: 2, capacityMax: 8, noiseDb: 50 });
        const campus = makeCampus([room]);
        const alwaysDown = (): number => 0;

        const next = driftLiveState(createLiveState(campus, 0), campus, alwaysDown, 1);
        expect(next.occupants[room.id]).toBe(1);
        expect(next.noiseDb[room.id]).toBe(49);
    });
});
