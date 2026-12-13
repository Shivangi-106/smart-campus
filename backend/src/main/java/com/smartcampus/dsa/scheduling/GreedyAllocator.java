package com.smartcampus.dsa.scheduling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.smartcampus.dsa.model.AllocationResult;
import com.smartcampus.dsa.model.RoomNode;
import com.smartcampus.dsa.model.SessionNode;
import com.smartcampus.dsa.structures.RoomAvailabilityIndex;

public final class GreedyAllocator {

    private GreedyAllocator() {
        // utility class: no objects needed
    }

    // Sessions must already be in priority order (hardest first).
    // Rooms are booked inside the given index.
    public static AllocationResult allocate(List<SessionNode> orderedSessions, List<RoomNode> rooms,
            RoomAvailabilityIndex index) {

        Map<Integer, Integer> sessionToRoom = new LinkedHashMap<>();
        List<Integer> unallocated = new ArrayList<>();

        for (SessionNode session : orderedSessions) {
            List<RoomNode> candidates = rankedCandidates(session, rooms, index);

            if (candidates.isEmpty()) {
                unallocated.add(session.id());
                continue;
            }

            RoomNode chosen = candidates.get(0);
            index.book(chosen.id(), session.startMinute(), session.endMinute(), session.id());
            sessionToRoom.put(session.id(), chosen.id());
        }

        return new AllocationResult(sessionToRoom, unallocated);
    }

    // All rooms that pass the hard rules for this session, best choice first
    public static List<RoomNode> rankedCandidates(SessionNode session, List<RoomNode> rooms,
            RoomAvailabilityIndex index) {

        List<RoomNode> candidates = new ArrayList<>();
        for (RoomNode room : rooms) {
            if (room.canHost(session) && index.isFree(room.id(), session.startMinute(), session.endMinute())) {
                candidates.add(room);
            }
        }

        candidates.sort(Comparator
                .comparingInt((RoomNode room) -> preferenceRank(session, room))
                .thenComparingInt(RoomNode::capacity)
                .thenComparingInt(RoomNode::id));

        return candidates;
    }

    // 0 = most preferred room; rooms not on the preference list rank last
    private static int preferenceRank(SessionNode session, RoomNode room) {
        int position = session.preferredRoomIds().indexOf(room.id());
        return position < 0 ? Integer.MAX_VALUE : position;
    }
}