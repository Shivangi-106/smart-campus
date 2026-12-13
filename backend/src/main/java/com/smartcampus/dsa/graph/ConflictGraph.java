package com.smartcampus.dsa.graph;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class ConflictGraph {

    // session id -> ids of all sessions it conflicts with (adjacency list)
    private final Map<Integer, Set<Integer>> adjacency = new LinkedHashMap<>();

    public void addNode(int sessionId) {
        adjacency.computeIfAbsent(sessionId, k -> new LinkedHashSet<>());
    }

    // Conflicts work both ways, so the edge is stored in both lists
    public void addEdge(int a, int b) {
        if (a == b) {
            return;
        }
        addNode(a);
        addNode(b);
        adjacency.get(a).add(b);
        adjacency.get(b).add(a);
    }

    public boolean hasEdge(int a, int b) {
        Set<Integer> neighbors = adjacency.get(a);
        return neighbors != null && neighbors.contains(b);
    }

    public Set<Integer> neighbors(int sessionId) {
        Set<Integer> found = adjacency.get(sessionId);
        return found == null ? Collections.emptySet() : Collections.unmodifiableSet(found);
    }

    // Degree = how many sessions this one conflicts with
    public int degree(int sessionId) {
        return neighbors(sessionId).size();
    }

    public Set<Integer> nodes() {
        return Collections.unmodifiableSet(adjacency.keySet());
    }

    public int nodeCount() {
        return adjacency.size();
    }

    public int edgeCount() {
        int total = 0;
        for (Set<Integer> neighbors : adjacency.values()) {
            total += neighbors.size();
        }
        return total / 2; // each edge was counted from both ends
    }
}