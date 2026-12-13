package com.smartcampus.dsa.graph;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.smartcampus.dsa.model.SessionNode;
import com.smartcampus.dsa.utils.TimeConflictChecker;

public final class GraphBuilder {

    private GraphBuilder() {
        // utility class: no objects needed
    }

    public static ConflictGraph build(List<SessionNode> sessions) {
        ConflictGraph graph = new ConflictGraph();

        // Sort by start time (then id) so the result is the same on every run
        List<SessionNode> sorted = new ArrayList<>(sessions);
        sorted.sort(Comparator.comparingInt(SessionNode::startMinute)
                .thenComparingInt(SessionNode::id));

        for (SessionNode session : sorted) {
            graph.addNode(session.id());
        }

        for (int i = 0; i < sorted.size(); i++) {
            SessionNode a = sorted.get(i);
            for (int j = i + 1; j < sorted.size(); j++) {
                SessionNode b = sorted.get(j);

                // Sorted by start time: once b starts after a ends,
                // no later session can overlap a either
                if (b.startMinute() >= a.endMinute()) {
                    break;
                }

                if (TimeConflictChecker.overlaps(a, b)
                        && a.requiredRoomType().equals(b.requiredRoomType())) {
                    graph.addEdge(a.id(), b.id());
                }
            }
        }
        return graph;
    }
}