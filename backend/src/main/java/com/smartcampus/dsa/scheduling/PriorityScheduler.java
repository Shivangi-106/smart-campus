package com.smartcampus.dsa.scheduling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import com.smartcampus.dsa.graph.ConflictGraph;
import com.smartcampus.dsa.model.RoomNode;
import com.smartcampus.dsa.model.SessionNode;

public final class PriorityScheduler {

    private PriorityScheduler() {
        // utility class: no objects needed
    }

    // Returns the sessions in the order they should be given rooms (hardest first)
    public static List<SessionNode> order(List<SessionNode> sessions, List<RoomNode> rooms, ConflictGraph graph) {

        // How many rooms could host each session? (session id -> count)
        Map<Integer, Integer> eligibleRooms = new HashMap<>();
        for (SessionNode session : sessions) {
            int count = 0;
            for (RoomNode room : rooms) {
                if (room.canHost(session)) {
                    count++;
                }
            }
            eligibleRooms.put(session.id(), count);
        }

        PriorityQueue<SessionNode> queue = new PriorityQueue<>(
                Comparator.comparingInt((SessionNode s) -> eligibleRooms.get(s.id()))
                        .thenComparingInt(s -> -graph.degree(s.id()))
                        .thenComparingInt(SessionNode::startMinute)
                        .thenComparingInt(SessionNode::id));

        queue.addAll(sessions);

        List<SessionNode> ordered = new ArrayList<>();
        while (!queue.isEmpty()) {
            ordered.add(queue.poll());
        }
        return ordered;
    }
}