package com.smartcampus.dsa.model;

public record RoomNode(
        int id,
        String name,
        String type,
        int capacity,
        boolean active) {

    // Hard rule check: right room type and enough seats
    public boolean canHost(SessionNode session) {
        return active
                && type.equals(session.requiredRoomType())
                && capacity >= session.requiredCapacity();
    }
}