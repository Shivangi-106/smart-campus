package com.smartcampus.dsa.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.smartcampus.dsa.graph.ConflictGraph;
import com.smartcampus.dsa.graph.GraphBuilder;
import com.smartcampus.dsa.model.AllocationResult;
import com.smartcampus.dsa.model.RoomNode;
import com.smartcampus.dsa.model.SessionNode;
import com.smartcampus.dsa.structures.RoomAvailabilityIndex;
import com.smartcampus.dsa.utils.TimeConflictChecker;

class BacktrackingAllocatorTest {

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

    // The tricky case described above
    private List<RoomNode> trickyRooms() {
        return List.of(room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70), room(3, "CLASSROOM", 40));
    }

    private List<SessionNode> trickySessions() {
        return List.of(
                session(1, "CLASSROOM", 60, 540, 600, List.of(1)), // A
                session(2, "CLASSROOM", 60, 600, 660, List.of(2)), // B
                session(3, "CLASSROOM", 30, 540, 660, List.of())); // C
    }

    // Room 3 is under maintenance for the whole morning
    private RoomAvailabilityIndex trickyIndex() {
        RoomAvailabilityIndex index = new RoomAvailabilityIndex();
        index.block(3, 480, 720);
        return index;
    }

    private List<SessionNode> priorityOrder(List<SessionNode> sessions, List<RoomNode> rooms) {
        ConflictGraph graph = GraphBuilder.build(sessions);
        return PriorityScheduler.order(sessions, rooms, graph);
    }

    // No two sessions that share a room may overlap in time
    private void assertNoDoubleBooking(List<SessionNode> sessions, AllocationResult result) {
        for (int i = 0; i < sessions.size(); i++) {
            for (int j = i + 1; j < sessions.size(); j++) {
                SessionNode a = sessions.get(i);
                SessionNode b = sessions.get(j);
                Integer roomA = result.sessionToRoom().get(a.id());
                Integer roomB = result.sessionToRoom().get(b.id());
                if (roomA != null && roomA.equals(roomB)) {
                    assertFalse(TimeConflictChecker.overlaps(a, b),
                            "Sessions " + a.id() + " and " + b.id() + " share room " + roomA + " at the same time");
                }
            }
        }
    }

    @Test
    void greedyFailsOnTheTrickyCaseEvenInPriorityOrder() {
        List<SessionNode> ordered = priorityOrder(trickySessions(), trickyRooms());
        assertEquals(List.of(1, 2, 3), ordered.stream().map(SessionNode::id).toList());

        AllocationResult result = GreedyAllocator.allocate(ordered, trickyRooms(), trickyIndex());

        assertFalse(result.isComplete());
        assertEquals(List.of(3), result.unallocated());
    }

    @Test
    void backtrackingSolvesTheTrickyCase() {
        List<SessionNode> sessions = trickySessions();
        List<SessionNode> ordered = priorityOrder(sessions, trickyRooms());
        RoomAvailabilityIndex index = trickyIndex();

        AllocationResult result = BacktrackingAllocator.allocate(ordered, trickyRooms(), index);

        assertTrue(result.isComplete());
        assertEquals(1, result.sessionToRoom().get(1)); // A stays in room 1
        assertEquals(1, result.sessionToRoom().get(2)); // B was moved from room 2 to room 1
        assertEquals(2, result.sessionToRoom().get(3)); // C gets room 2 for the whole slot
        assertNoDoubleBooking(sessions, result);

        // The final bookings stay in the index
        assertFalse(index.isFree(1, 540, 660));
        assertFalse(index.isFree(2, 540, 660));
    }

    @Test
    void givesTheSameAnswerAsGreedyWhenGreedyWorks() {
        List<RoomNode> rooms = List.of(
                room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70), room(3, "CLASSROOM", 70));
        List<SessionNode> sessions = List.of(
                session(1, "CLASSROOM", 60, 540, 600, List.of()),
                session(2, "CLASSROOM", 60, 540, 600, List.of()),
                session(3, "CLASSROOM", 60, 540, 600, List.of()));

        AllocationResult greedy = GreedyAllocator.allocate(sessions, rooms, new RoomAvailabilityIndex());
        AllocationResult backtracking = BacktrackingAllocator.allocate(sessions, rooms, new RoomAvailabilityIndex());

        assertTrue(backtracking.isComplete());
        assertEquals(greedy.sessionToRoom(), backtracking.sessionToRoom());
    }

    @Test
    void impossibleCaseReturnsTheBestPartialResult() {
        // Two sessions at the same time, only one room: one of them cannot be placed
        List<RoomNode> rooms = List.of(room(1, "CLASSROOM", 70));
        List<SessionNode> sessions = List.of(
                session(1, "CLASSROOM", 60, 540, 600, List.of()),
                session(2, "CLASSROOM", 60, 540, 600, List.of()));

        AllocationResult result = BacktrackingAllocator.allocate(sessions, rooms, new RoomAvailabilityIndex());

        assertFalse(result.isComplete());
        assertEquals(List.of(2), result.unallocated());
        assertEquals(1, result.sessionToRoom().get(1));
        assertNoDoubleBooking(sessions, result);
    }

    @Test
    void sessionWithNoEligibleRoomIsSetAside() {
        // No lab exists, so the practical can never be placed, but the lecture still can
        List<RoomNode> rooms = List.of(room(1, "CLASSROOM", 70));
        List<SessionNode> sessions = List.of(
                session(1, "LAB", 30, 540, 600, List.of()),
                session(2, "CLASSROOM", 60, 540, 600, List.of()));

        AllocationResult result = BacktrackingAllocator.allocate(sessions, rooms, new RoomAvailabilityIndex());

        assertFalse(result.isComplete());
        assertEquals(List.of(1), result.unallocated());
        assertEquals(1, result.sessionToRoom().get(2));
    }

    @Test
    void nodeLimitStopsTheSearchAndFallsBackToGreedy() {
        List<SessionNode> ordered = priorityOrder(trickySessions(), trickyRooms());

        // A limit of 1 attempt is far too small to solve the tricky case
        AllocationResult result = BacktrackingAllocator.allocate(ordered, trickyRooms(), trickyIndex(), 1);

        assertFalse(result.isComplete());
        assertEquals(List.of(3), result.unallocated());
        assertEquals(2, result.sessionToRoom().size()); // A and B still got rooms
    }
}