package com.smartcampus.dsa.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.smartcampus.dsa.graph.ConflictGraph;
import com.smartcampus.dsa.graph.GraphBuilder;
import com.smartcampus.dsa.model.AllocationResult;
import com.smartcampus.dsa.model.RoomNode;
import com.smartcampus.dsa.model.SessionNode;
import com.smartcampus.dsa.structures.RoomAvailabilityIndex;

class GreedyAllocatorTest {

    // Times are minutes since midnight: 9:00 = 540, 10:00 = 600, 11:00 = 660

    private SessionNode session(int id, String roomType, int seatsNeeded, int start, int end,
            List<Integer> preferredRoomIds) {
        String sessionType = roomType.equals("LAB") ? "PRACTICAL" : "LECTURE";
        return new SessionNode(id, 1, "MCA FY A", null, null, "Java",
                sessionType, roomType, seatsNeeded, start, end, preferredRoomIds);
    }

    private RoomNode room(int id, String type, int capacity) {
        return new RoomNode(id, "Room " + id, type, capacity, true);
    }

    private AllocationResult run(List<SessionNode> ordered, List<RoomNode> rooms) {
        return GreedyAllocator.allocate(ordered, rooms, new RoomAvailabilityIndex());
    }

    @Test
    void preferredRoomWinsEvenWhenSmallerRoomIsFree() {
        List<RoomNode> rooms = List.of(room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 40));
        List<SessionNode> sessions = List.of(session(1, "CLASSROOM", 30, 540, 600, List.of(1)));

        AllocationResult result = run(sessions, rooms);

        assertEquals(1, result.sessionToRoom().get(1));
    }

    @Test
    void smallestFittingRoomIsChosenWhenNoPreference() {
        List<RoomNode> rooms = List.of(room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 40));
        List<SessionNode> sessions = List.of(session(1, "CLASSROOM", 30, 540, 600, List.of()));

        AllocationResult result = run(sessions, rooms);

        assertEquals(2, result.sessionToRoom().get(1));
    }

    @Test
    void hardRulesLeaveSessionsUnallocated() {
        // Only one 40-seat classroom exists: no lab, and too small for 60 students
        List<RoomNode> rooms = List.of(room(1, "CLASSROOM", 40));
        List<SessionNode> sessions = List.of(
                session(1, "LAB", 30, 540, 600, List.of()),
                session(2, "CLASSROOM", 60, 540, 600, List.of()));

        AllocationResult result = run(sessions, rooms);

        assertFalse(result.isComplete());
        assertEquals(List.of(1, 2), result.unallocated());
        assertTrue(result.sessionToRoom().isEmpty());
    }

    @Test
    void overlappingSessionsGetDifferentRooms() {
        List<RoomNode> rooms = List.of(
                room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70), room(3, "CLASSROOM", 70));
        List<SessionNode> sessions = List.of(
                session(1, "CLASSROOM", 60, 540, 600, List.of()),
                session(2, "CLASSROOM", 60, 540, 600, List.of()),
                session(3, "CLASSROOM", 60, 540, 600, List.of()));

        AllocationResult result = run(sessions, rooms);

        assertTrue(result.isComplete());
        assertEquals(3, new HashSet<>(result.sessionToRoom().values()).size());
    }

    @Test
    void backToBackSessionsCanShareARoom() {
        List<RoomNode> rooms = List.of(room(1, "CLASSROOM", 70));
        List<SessionNode> sessions = List.of(
                session(1, "CLASSROOM", 60, 540, 600, List.of()),
                session(2, "CLASSROOM", 60, 600, 660, List.of()));

        AllocationResult result = run(sessions, rooms);

        assertTrue(result.isComplete());
        assertEquals(1, result.sessionToRoom().get(1));
        assertEquals(1, result.sessionToRoom().get(2));
    }

    @Test
    void blockedRoomIsSkipped() {
        List<RoomNode> rooms = List.of(room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70));
        List<SessionNode> sessions = List.of(session(1, "CLASSROOM", 60, 540, 600, List.of(1)));

        RoomAvailabilityIndex index = new RoomAvailabilityIndex();
        index.block(1, 480, 720); // preferred room is under maintenance

        AllocationResult result = GreedyAllocator.allocate(sessions, rooms, index);

        assertEquals(2, result.sessionToRoom().get(1));
    }

    // Shared setup for the next two tests:
    // Session 1 needs 30 seats and prefers room 1. Session 2 needs 60 seats.
    // Room 1 holds 70, room 2 holds only 40, so session 2 can ONLY use room 1.
    private List<RoomNode> hardCaseRooms() {
        return List.of(room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 40));
    }

    private List<SessionNode> hardCaseSessions() {
        return List.of(
                session(1, "CLASSROOM", 30, 540, 600, List.of(1)),
                session(2, "CLASSROOM", 60, 540, 600, List.of()));
    }

    @Test
    void badOrderMakesGreedyFail() {
        // Careless order: session 1 takes room 1 first, leaving nothing for session 2
        AllocationResult result = run(hardCaseSessions(), hardCaseRooms());

        assertFalse(result.isComplete());
        assertEquals(List.of(2), result.unallocated());
        assertEquals(1, result.sessionToRoom().get(1));
    }

    @Test
    void priorityOrderFixesTheSameCase() {
        List<SessionNode> sessions = hardCaseSessions();
        List<RoomNode> rooms = hardCaseRooms();
        ConflictGraph graph = GraphBuilder.build(sessions);

        List<SessionNode> ordered = PriorityScheduler.order(sessions, rooms, graph);
        AllocationResult result = run(ordered, rooms);

        assertTrue(result.isComplete());
        assertEquals(1, result.sessionToRoom().get(2)); // the hard session gets room 1
        assertEquals(2, result.sessionToRoom().get(1)); // the easy one moves to room 2
    }

    @Test
    void sameInputAlwaysGivesSameResult() {
        List<RoomNode> rooms = List.of(
                room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70), room(3, "CLASSROOM", 70));
        List<SessionNode> sessions = List.of(
                session(1, "CLASSROOM", 60, 540, 600, List.of()),
                session(2, "CLASSROOM", 60, 540, 600, List.of()),
                session(3, "CLASSROOM", 60, 540, 600, List.of()));

        Map<Integer, Integer> first = run(sessions, rooms).sessionToRoom();
        Map<Integer, Integer> second = run(sessions, rooms).sessionToRoom();

        assertEquals(first, second);
    }
}