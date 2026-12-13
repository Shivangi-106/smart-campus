package com.smartcampus.dsa.scheduling;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.smartcampus.dsa.model.AllocationResult;
import com.smartcampus.dsa.model.RoomNode;
import com.smartcampus.dsa.model.SessionNode;
import com.smartcampus.dsa.structures.RoomAvailabilityIndex;

public final class BacktrackingAllocator {

    // Maximum number of attempts before the search gives up
    public static final int DEFAULT_NODE_LIMIT = 200_000;

    private BacktrackingAllocator() {
        // utility class: no objects needed
    }

    public static AllocationResult allocate(List<SessionNode> orderedSessions, List<RoomNode> rooms,
            RoomAvailabilityIndex index) {
        return allocate(orderedSessions, rooms, index, DEFAULT_NODE_LIMIT);
    }

    // Sessions must already be in priority order (hardest first).
    // On success the rooms stay booked in the given index, same as GreedyAllocator.
    public static AllocationResult allocate(List<SessionNode> orderedSessions, List<RoomNode> rooms,
            RoomAvailabilityIndex index, int nodeLimit) {

        // Step 1: set aside sessions that cannot be placed in any room at all
        List<Integer> impossible = new ArrayList<>();
        List<SessionNode> placeable = new ArrayList<>();
        for (SessionNode session : orderedSessions) {
            if (GreedyAllocator.rankedCandidates(session, rooms, index).isEmpty()) {
                impossible.add(session.id());
            } else {
                placeable.add(session);
            }
        }

        // Step 2: search for a complete assignment of the rest
        Search search = new Search(placeable, rooms, index, nodeLimit);
        if (search.solve(0)) {
            return new AllocationResult(search.assignment, impossible);
        }

        // Step 3: no complete answer (impossible case or limit reached).
        // The search released all its bookings, so greedy gives the best partial result.
        AllocationResult partial = GreedyAllocator.allocate(placeable, rooms, index);
        List<Integer> unallocated = new ArrayList<>(impossible);
        unallocated.addAll(partial.unallocated());
        return new AllocationResult(partial.sessionToRoom(), unallocated);
    }

    // Holds the state of one search
    private static final class Search {
        private final List<SessionNode> sessions;
        private final List<RoomNode> rooms;
        private final RoomAvailabilityIndex index;
        private final int nodeLimit;
        private int nodesTried = 0;
        private final Map<Integer, Integer> assignment = new LinkedHashMap<>();

        Search(List<SessionNode> sessions, List<RoomNode> rooms, RoomAvailabilityIndex index, int nodeLimit) {
            this.sessions = sessions;
            this.rooms = rooms;
            this.index = index;
            this.nodeLimit = nodeLimit;
        }

        // Tries to give a room to the session at 'position' and everything after it
        boolean solve(int position) {
            if (position == sessions.size()) {
                return true; // every session has a room
            }
            if (++nodesTried > nodeLimit) {
                return false; // give up; everything unwinds and releases its bookings
            }

            SessionNode session = sessions.get(position);
            for (RoomNode room : GreedyAllocator.rankedCandidates(session, rooms, index)) {
                index.book(room.id(), session.startMinute(), session.endMinute(), session.id());
                assignment.put(session.id(), room.id());

                if (solve(position + 1)) {
                    return true;
                }

                // Dead end below: take this choice back and try the next room
                index.release(room.id(), session.startMinute(), session.id());
                assignment.remove(session.id());
            }
            return false;
        }
    }
}