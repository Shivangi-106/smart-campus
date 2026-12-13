package com.smartcampus.dsa.structures;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.smartcampus.dsa.utils.TimeConflictChecker;

public class RoomAvailabilityIndex {

    // room id -> booked slots {start, end, sessionId}, sorted by start, never overlapping
    private final Map<Integer, List<int[]>> booked = new HashMap<>();

    // room id -> blocked periods {start, end} (events, maintenance); few, so a simple list is enough
    private final Map<Integer, List<int[]>> blocked = new HashMap<>();

    // Mark a room as unavailable for a time range
    public void block(int roomId, int startMinute, int endMinute) {
        blocked.computeIfAbsent(roomId, k -> new ArrayList<>()).add(new int[] { startMinute, endMinute });
    }

    public boolean isFree(int roomId, int startMinute, int endMinute) {
        for (int[] period : blocked.getOrDefault(roomId, List.of())) {
            if (TimeConflictChecker.overlaps(startMinute, endMinute, period[0], period[1])) {
                return false;
            }
        }

        List<int[]> slots = booked.get(roomId);
        if (slots == null || slots.isEmpty()) {
            return true;
        }

        // Binary search: first slot that starts at or after the new start
        int index = firstStartingAtOrAfter(slots, startMinute);

        // The slot just before could still be running when the new one starts
        if (index > 0 && slots.get(index - 1)[1] > startMinute) {
            return false;
        }
        // The slot just after could start before the new one ends
        if (index < slots.size() && slots.get(index)[0] < endMinute) {
            return false;
        }
        return true;
    }

    // Returns true if the room was free and is now booked
    public boolean book(int roomId, int startMinute, int endMinute, int sessionId) {
        if (!isFree(roomId, startMinute, endMinute)) {
            return false;
        }
        List<int[]> slots = booked.computeIfAbsent(roomId, k -> new ArrayList<>());
        int index = firstStartingAtOrAfter(slots, startMinute);
        slots.add(index, new int[] { startMinute, endMinute, sessionId });
        return true;
    }

    // Undo a booking (used by backtracking when it takes back a choice)
    public void release(int roomId, int startMinute, int sessionId) {
        List<int[]> slots = booked.get(roomId);
        if (slots == null) {
            return;
        }
        int index = firstStartingAtOrAfter(slots, startMinute);
        if (index < slots.size() && slots.get(index)[0] == startMinute && slots.get(index)[2] == sessionId) {
            slots.remove(index);
        }
    }

    // Binary search: index of the first slot whose start is >= startMinute
    private int firstStartingAtOrAfter(List<int[]> slots, int startMinute) {
        int low = 0;
        int high = slots.size();
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (slots.get(mid)[0] < startMinute) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low;
    }
}