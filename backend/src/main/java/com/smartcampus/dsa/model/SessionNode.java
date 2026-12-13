package com.smartcampus.dsa.model;

import java.util.List;

public record SessionNode(
        int id,
        int divisionId,
        String divisionName,
        Integer batchId,
        String batchName,
        String subjectName,
        String sessionType,
        String requiredRoomType,
        int requiredCapacity,
        int startMinute,
        int endMinute,
        List<Integer> preferredRoomIds) {

    public boolean isBatchSession() {
        return batchId != null;
    }
}