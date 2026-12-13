package com.smartcampus.dsa.structures;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RoomAvailabilityIndexTest {

    // Times are minutes since midnight: 9:00 = 540, 10:00 = 600, 11:00 = 660,
    // 12:00 = 720, 13:00 = 780, 14:00 = 840

    @Test
    void emptyRoomIsFree() {
        RoomAvailabilityIndex index = new RoomAvailabilityIndex();

        assertTrue(index.isFree(1, 540, 600));
    }

    @Test
    void bookedSlotBlocksOverlappingTimes() {
        RoomAvailabilityIndex index = new RoomAvailabilityIndex();
        assertTrue(index.book(1, 540, 660, 10)); // 9-11

        assertFalse(index.isFree(1, 540, 600)); // same start
        assertFalse(index.isFree(1, 600, 720)); // starts inside
        assertFalse(index.isFree(1, 480, 570)); // ends inside
        assertFalse(index.book(1, 600, 660, 11)); // booking attempt fails
    }

    @Test
    void backToBackBookingsAreAllowed() {
        RoomAvailabilityIndex index = new RoomAvailabilityIndex();
        assertTrue(index.book(1, 540, 600, 10)); // 9-10

        assertTrue(index.isFree(1, 600, 660)); // 10-11
        assertTrue(index.book(1, 600, 660, 11));
        assertTrue(index.isFree(1, 480, 540)); // 8-9
    }

    @Test
    void slotsBookedOutOfOrderStillWork() {
        RoomAvailabilityIndex index = new RoomAvailabilityIndex();
        assertTrue(index.book(1, 780, 840, 3)); // 13-14
        assertTrue(index.book(1, 540, 600, 1)); // 9-10
        assertTrue(index.book(1, 660, 720, 2)); // 11-12

        assertTrue(index.isFree(1, 600, 660)); // 10-11 gap is free
        assertTrue(index.isFree(1, 720, 780)); // 12-13 gap is free
        assertFalse(index.isFree(1, 570, 630)); // clips the 9-10 slot
        assertFalse(index.isFree(1, 700, 800)); // clips the 11-12 and 13-14 slots
    }

    @Test
    void releaseFreesTheRoom() {
        RoomAvailabilityIndex index = new RoomAvailabilityIndex();
        index.book(1, 540, 600, 10);

        index.release(1, 540, 99); // wrong session id: nothing happens
        assertFalse(index.isFree(1, 540, 600));

        index.release(1, 540, 10); // correct session id: slot is freed
        assertTrue(index.isFree(1, 540, 600));
    }

    @Test
    void blockedPeriodStopsBookings() {
        RoomAvailabilityIndex index = new RoomAvailabilityIndex();
        index.block(1, 600, 720); // 10-12 maintenance

        assertFalse(index.isFree(1, 600, 660));
        assertFalse(index.isFree(1, 660, 780));
        assertFalse(index.book(1, 660, 720, 5));
        assertTrue(index.isFree(1, 540, 600)); // before the block
        assertTrue(index.isFree(1, 720, 780)); // after the block
    }

    @Test
    void roomsAreIndependent() {
        RoomAvailabilityIndex index = new RoomAvailabilityIndex();
        index.book(1, 540, 600, 10);

        assertTrue(index.isFree(2, 540, 600));
        assertTrue(index.book(2, 540, 600, 11));
    }
}