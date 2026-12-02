import { describe, expect, it } from "vitest";

import { computeRoomStatus } from "@/domain/availability";
import { applyRoomFilters, buildRoomFilters, emptySelection, TeamRoomFilter } from "@/domain/filters";
import { makeCampus, makeRoom, stateAt } from "@/domain/testing/fixtures";

/**
 * Gets the status of a single room at 10:00.
 * @param overrides The room fields to change.
 * @returns The status.
 */
function statusOf(overrides: Parameters<typeof makeRoom>[0]) {
    const room = makeRoom(overrides);
    return computeRoomStatus(stateAt(makeCampus([room]), "10:00"), room);
}

describe("TeamRoomFilter", () => {
    const teamOfFour = new TeamRoomFilter(4);

    it("needsEnoughFreeSeats", () => {
        // 8 seats, 5 taken -> 3 free: not enough for 4
        expect(teamOfFour.matches(statusOf({ capacityMax: 8, occupants: 5 }))).toBe(false);
        expect(teamOfFour.matches(statusOf({ capacityMax: 8, occupants: 4 }))).toBe(true);
    });

    it("needsTheTeamSizeWithinTheRoomsCapacityRange", () => {
        expect(teamOfFour.matches(statusOf({ capacityMin: 6, capacityMax: 12, occupants: 0 }))).toBe(false);
        expect(teamOfFour.matches(statusOf({ capacityMin: 4, capacityMax: 4, occupants: 0 }))).toBe(true);
    });

    it("saysWhatItGuarantees", () => {
        expect(teamOfFour.description).toBe("Au moins 4 places libres");
    });
});

describe("filter combination", () => {
    it("outletsNeedOnePerTeammateWithTheTeamFilter", () => {
        const status = statusOf({ capacityMax: 8, occupants: 0, outletsFree: 3 });
        const solo = buildRoomFilters({ ...emptySelection(4), outlets: true });
        const team = buildRoomFilters({ ...emptySelection(4), outlets: true, team: true });

        expect(applyRoomFilters([status], solo)).toHaveLength(1);
        expect(applyRoomFilters([status], team)).toHaveLength(0);
    });

    it("quietKeepsSilentAndCalmOnly", () => {
        const quiet = buildRoomFilters({ ...emptySelection(4), quiet: true });

        expect(applyRoomFilters([statusOf({ noiseDb: 49 })], quiet)).toHaveLength(1);
        expect(applyRoomFilters([statusOf({ noiseDb: 50 })], quiet)).toHaveLength(0);
    });

    it("neverReturnsUnavailableRooms", () => {
        const full = statusOf({ capacityMax: 4, occupants: 4 });
        expect(applyRoomFilters([full], [])).toHaveLength(0);
    });
});
