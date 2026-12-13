package com.smartcampus.dsa.utils;

import com.smartcampus.dsa.model.SessionNode;

public final class TimeConflictChecker {

    private TimeConflictChecker() {
        // utility class: no objects needed
    }

    // Interval overlap: [startA, endA) and [startB, endB)
    public static boolean overlaps(int startA, int endA, int startB, int endB) {
        return startA < endB && startB < endA;
    }

    public static boolean overlaps(SessionNode a, SessionNode b) {
        return overlaps(a.startMinute(), a.endMinute(), b.startMinute(), b.endMinute());
    }
}