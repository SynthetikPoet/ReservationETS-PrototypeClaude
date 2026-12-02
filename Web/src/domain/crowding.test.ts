import { describe, expect, it } from "vitest";

import { computeCrowding, crowdingLevel, formatPercent } from "@/domain/crowding";
import { noiseLevel } from "@/domain/noise";
import { summarizeBuilding } from "@/domain/summary";
import { makeCampus, makeRoom, stateAt, TEST_RULES } from "@/domain/testing/fixtures";

describe("crowding", () => {
    it.each([
        [0, "calm"],
        [0.49, "calm"],
        [0.5, "moderate"],
        [0.79, "moderate"],
        [0.8, "full"],
        [1, "full"],
    ])("ratio %s is %s", (ratio, level) => {
        expect(crowdingLevel(TEST_RULES, ratio)).toBe(level);
    });

    it("sumsOccupantsOverSumOfCapacities", () => {
        // 3 + 9 = 12 people over 10 + 10 = 20 seats -> 60 %
        const crowding = computeCrowding(TEST_RULES, [
            { occupants: 3, capacityMax: 10 },
            { occupants: 9, capacityMax: 10 },
        ]);

        expect(crowding.ratio).toBeCloseTo(0.6);
        expect(crowding.level).toBe("moderate");
        expect(formatPercent(crowding.ratio)).toBe("60 %");
    });

    it("anEmptyGroupIsCalm", () => {
        expect(computeCrowding(TEST_RULES, []).level).toBe("calm");
    });

    it("countsClassesInProgress", () => {
        const classNow = { day: 1, start: "14:00", end: "16:00", course: "LOG121", type: "Cours", enrolled: 8 };
        const room = makeRoom({ occupants: 0, capacityMax: 10, schedule: [classNow] });
        const summary = summarizeBuilding(stateAt(makeCampus([room]), "14:30"), makeCampus([room]).buildings[0], []);

        expect(summary.crowding.occupants).toBe(8);
        expect(summary.crowding.level).toBe("full");
        expect(summary.freeRooms).toHaveLength(0);
    });
});

describe("noise", () => {
    it.each([
        [39, "silent"],
        [40, "quiet"],
        [49, "quiet"],
        [50, "lively"],
        [60, "loud"],
    ])("%s dB is %s", (db, level) => {
        expect(noiseLevel(TEST_RULES, db)).toBe(level);
    });
});
