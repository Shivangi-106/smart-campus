package com.smartcampus.dsa.graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.smartcampus.dsa.model.SessionNode;

class GraphBuilderTest {

    // Times are minutes since midnight: 9:00 = 540, 10:00 = 600, 11:00 = 660, 12:00 = 720, 13:00 = 780
    private SessionNode session(int id, String roomType, int start, int end) {
        String sessionType = roomType.equals("LAB") ? "PRACTICAL" : "LECTURE";
        return new SessionNode(id, 1, "MCA FY A", null, null, "Java",
                sessionType, roomType, 60, start, end, List.of());
    }

    @Test
    void overlappingClassroomSessionsAreConnected() {
        ConflictGraph graph = GraphBuilder.build(List.of(
                session(1, "CLASSROOM", 540, 600),
                session(2, "CLASSROOM", 540, 600)));

        assertTrue(graph.hasEdge(1, 2));
        assertTrue(graph.hasEdge(2, 1));
    }

    @Test
    void backToBackSessionsAreNotConnected() {
        ConflictGraph graph = GraphBuilder.build(List.of(
                session(1, "CLASSROOM", 540, 600),
                session(2, "CLASSROOM", 600, 660)));

        assertFalse(graph.hasEdge(1, 2));
    }

    @Test
    void differentRoomTypesAreNotConnected() {
        ConflictGraph graph = GraphBuilder.build(List.of(
                session(1, "CLASSROOM", 540, 660),
                session(2, "LAB", 540, 660)));

        assertFalse(graph.hasEdge(1, 2));
    }

    @Test
    void chainOfSessionsHasOnlyTheRightEdges() {
        // A: 9-11, B: 10-12, C: 11-13  ->  A-B overlap, B-C overlap, A-C do not
        ConflictGraph graph = GraphBuilder.build(List.of(
                session(1, "CLASSROOM", 540, 660),
                session(2, "CLASSROOM", 600, 720),
                session(3, "CLASSROOM", 660, 780)));

        assertTrue(graph.hasEdge(1, 2));
        assertTrue(graph.hasEdge(2, 3));
        assertFalse(graph.hasEdge(1, 3));
        assertEquals(3, graph.nodeCount());
        assertEquals(2, graph.edgeCount());
        assertEquals(2, graph.degree(2));
    }
}