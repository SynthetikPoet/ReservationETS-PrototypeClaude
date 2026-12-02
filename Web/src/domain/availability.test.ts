import { describe, expect, it } from "vitest";

import { computeRoomStatus } from "@/domain/availability";
import { parseTime } from "@/domain/time";
import { makeAlert, makeCampus, makeRoom, stateAt } from "@/domain/testing/fixtures";

const LAB_MONDAY_14_TO_16 = { day: 1, start: "14:00", end: "16:00", course: "LOG121", type: "Cours", enrolled: 6 };

describe("availability", () => {
    it("aClassInProgressMakesTheRoomUnavailableAndUsesEnrolment", () => {
        const room = makeRoom({ occupants: 1, schedule: [LAB_MONDAY_14_TO_16] });
        const status = computeRoomStatus(stateAt(makeCampus([room]), "14:30"), room);

        expect(status.isAvailable).toBe(false);
        expect(status.unavailableReason).toBe("class");
        expect(status.occupants).toBe(6);
        expect(status.freeUntil).toBeNull();
    });

    it("theClassEndIsExclusive", () => {
        const room = makeRoom({ schedule: [LAB_MONDAY_14_TO_16] });
        const status = computeRoomStatus(stateAt(makeCampus([room]), "16:00"), room);

        expect(status.isAvailable).toBe(true);
    });

    it("aFullRoomIsNotAvailable", () => {
        const room = makeRoom({ occupants: 8, capacityMax: 8 });
        const status = computeRoomStatus(stateAt(makeCampus([room]), "10:00"), room);

        expect(status.unavailableReason).toBe("full");
        expect(status.freeSeats).toBe(0);
    });

    it("aCriticalAlertOnTheBuildingBlocksTheRoom", () => {
        const room = makeRoom();
        const campus = makeCampus([room], [makeAlert({ start: "13:00", end: "13:30" })]);

        expect(computeRoomStatus(stateAt(campus, "13:10"), room).unavailableReason).toBe("alert");
        expect(computeRoomStatus(stateAt(campus, "13:30"), room).isAvailable).toBe(true);
    });

    it("aWarningDoesNotBlockTheRoom", () => {
        const room = makeRoom();
        const campus = makeCampus([room], [makeAlert({ severity: "warning", start: "11:00", end: "15:00" })]);

        expect(computeRoomStatus(stateAt(campus, "12:00"), room).isAvailable).toBe(true);
    });

    it("anInfoClosureOnlyBlocksItsOwnFloor", () => {
        const room = makeRoom({ floor: 2 });
        const otherFloor = makeCampus(
            [room],
            [makeAlert({ severity: "info", floor: 3, start: "07:00", end: "17:00" })],
        );
        const sameFloor = makeCampus([room], [makeAlert({ severity: "info", floor: 2, start: "07:00", end: "17:00" })]);

        expect(computeRoomStatus(stateAt(otherFloor, "12:00"), room).isAvailable).toBe(true);
        expect(computeRoomStatus(stateAt(sameFloor, "12:00"), room).unavailableReason).toBe("alert");
    });

    it("theBuildingIsClosedOutsideItsHours", () => {
        const room = makeRoom();
        expect(computeRoomStatus(stateAt(makeCampus([room]), "06:59"), room).unavailableReason).toBe("closed");
    });
});

describe("freeUntil", () => {
    it("picksTheNextClassWhenItComesFirst", () => {
        const room = makeRoom({ schedule: [LAB_MONDAY_14_TO_16] });
        const campus = makeCampus([room], [makeAlert({ start: "15:00", end: "15:30" })]);
        const status = computeRoomStatus(stateAt(campus, "12:02"), room);

        expect(status.freeUntil).toBe(parseTime("14:00"));
        expect(status.freeUntilCause).toBe("class");
        expect(status.minutesLeft).toBe(118);
    });

    it("picksTheNextBlockingAlertWhenItComesFirst", () => {
        const room = makeRoom({ schedule: [LAB_MONDAY_14_TO_16] });
        const campus = makeCampus([room], [makeAlert({ start: "13:00", end: "13:30" })]);
        const status = computeRoomStatus(stateAt(campus, "12:00"), room);

        expect(status.freeUntil).toBe(parseTime("13:00"));
        expect(status.freeUntilCause).toBe("alert");
    });

    it("ignoresWarningsAndOtherDays", () => {
        const tuesdayClass = { ...LAB_MONDAY_14_TO_16, day: 2 };
        const room = makeRoom({ schedule: [tuesdayClass] });
        const campus = makeCampus([room], [makeAlert({ severity: "warning", start: "13:00", end: "14:00" })]);
        const status = computeRoomStatus(stateAt(campus, "12:00"), room);

        expect(status.freeUntil).toBe(parseTime("23:00"));
        expect(status.freeUntilCause).toBe("closing");
    });

    it("warnsWhenLessThanTheShortStayThresholdRemains", () => {
        const room = makeRoom({ schedule: [LAB_MONDAY_14_TO_16] });
        const campus = makeCampus([room]);

        expect(computeRoomStatus(stateAt(campus, "13:31"), room).isShortStay).toBe(true);
        expect(computeRoomStatus(stateAt(campus, "13:30"), room).isShortStay).toBe(false);
    });
});
