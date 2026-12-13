package com.smartcampus.dsa.model;

import java.util.List;
import java.util.Map;

public record AllocationResult(
        Map<Integer, Integer> sessionToRoom,
        List<Integer> unallocated) {

    public boolean isComplete() {
        return unallocated.isEmpty();
    }
}