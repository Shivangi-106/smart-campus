package com.smartcampus.dsa.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.smartcampus.dsa.graph.ConflictGraph;
import com.smartcampus.dsa.graph.GraphBuilder;
import com.smartcampus.dsa.model.RoomNode;
import com.smartcampus.dsa.model.SessionNode;

class PrioritySchedulerTest {

    // Times are minutes since midnight: 8:00 = 480, 9:00 = 540, 10:00 = 600, 11:00 = 660, 12:00 = 720

    private SessionNode session(int id, String roomType, int seatsNeeded, int start, int end) {
        String sessionType = roomType.equals("LAB") ? "PRACTICAL" : "LECTURE";
        return new SessionNode(id, 1, "MCA FY A", null, null, "Java",
                sessionType, roomType, seatsNeeded, start, end, List.of());
    }

    private RoomNode room(int id, String type, int capacity) {
        return new RoomNode(id, "Room " + id, type, capacity, true);
    }

    private List<Integer> orderedIds(List<SessionNode> sessions, List<RoomNode> rooms) {
        ConflictGraph graph = GraphBuilder.build(sessions);
        return PriorityScheduler.order(sessions, rooms, graph).stream()
                .map(SessionNode::id)
                .toList();
    }

    @Test
    void sessionWithFewerEligibleRoomsGoesFirst() {
        // 3 classrooms and only 2 labs: the lab session is harder to place
        List<RoomNode> rooms = List.of(
                room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70), room(3, "CLASSROOM", 70),
                room(4, "LAB", 35), room(5, "LAB", 35));
        List<SessionNode> sessions = List.of(
                session(1, "CLASSROOM", 60, 540, 600),
                session(2, "LAB", 30, 540, 600));

        assertEquals(List.of(2, 1), orderedIds(sessions, rooms));
    }

    @Test
    void sessionNeedingABigRoomGoesFirst() {
        // Only 2 of the 3 classrooms hold 60 students, so the 60-seat session is harder
        List<RoomNode> rooms = List.of(
                room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70), room(3, "CLASSROOM", 40));
        List<SessionNode> sessions = List.of(
                session(1, "CLASSROOM", 30, 540, 600),
                session(2, "CLASSROOM", 60, 540, 600));

        assertEquals(List.of(2, 1), orderedIds(sessions, rooms));
    }

    @Test
    void moreConflictsGoesFirstWhenRoomChoiceIsEqual() {
        List<RoomNode> rooms = List.of(
                room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70), room(3, "CLASSROOM", 70));
        // Session 1 starts earliest but clashes with nobody.
        // Sessions 2 and 3 clash with each other, so they go first.
        List<SessionNode> sessions = List.of(
                session(1, "CLASSROOM", 60, 480, 540),
                session(2, "CLASSROOM", 60, 540, 600),
                session(3, "CLASSROOM", 60, 540, 600));

        assertEquals(List.of(2, 3, 1), orderedIds(sessions, rooms));
    }

    @Test
    void ties_are_broken_by_start_time_and_order_never_changes() {
        List<RoomNode> rooms = List.of(
                room(1, "CLASSROOM", 70), room(2, "CLASSROOM", 70));
        // Same difficulty, no clashes: the earlier session goes first, even with a higher id
        List<SessionNode> sessions = List.of(
                session(5, "CLASSROOM", 60, 660, 720),
                session(4, "CLASSROOM", 60, 540, 600));

        List<Integer> first = orderedIds(sessions, rooms);
        List<Integer> second = orderedIds(sessions, rooms);

        assertEquals(List.of(4, 5), first);
        assertEquals(first, second);
    }
}