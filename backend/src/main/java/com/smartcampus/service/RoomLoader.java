package com.smartcampus.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class RoomLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RoomLoader.class);
    private static final String CSV_PATH = "data/rooms.csv";
    private static final List<String> TYPES = List.of("CLASSROOM", "LAB");

    private final JdbcTemplate jdbc;

    public RoomLoader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        List<Object[]> rows = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(CSV_PATH).getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (lineNo == 1 || line.isBlank()) {
                    continue; // skip header and empty lines
                }
                rows.add(parseLine(line, lineNo));
            }
        }

        // Insert new rooms, update existing ones (matched by unique room name)
        jdbc.batchUpdate(
                "INSERT INTO room (name, type, capacity, active) VALUES (?, ?, ?, ?) AS new_room "
                        + "ON DUPLICATE KEY UPDATE type = new_room.type, "
                        + "capacity = new_room.capacity, active = new_room.active",
                rows);

        log.info("Loaded {} rooms from {}", rows.size(), CSV_PATH);
    }

    private Object[] parseLine(String line, int lineNo) {
        String[] p = line.split(",", -1);
        if (p.length < 4) {
            throw new IllegalStateException("rooms.csv line " + lineNo + ": expected 4 columns but found " + p.length);
        }

        String name = p[0].trim();
        String type = p[1].trim().toUpperCase();
        if (name.isEmpty()) {
            throw new IllegalStateException("rooms.csv line " + lineNo + ": room name is empty");
        }
        if (!TYPES.contains(type)) {
            throw new IllegalStateException("rooms.csv line " + lineNo + ": type must be CLASSROOM or LAB, found '" + p[1] + "'");
        }

        int capacity;
        try {
            capacity = Integer.parseInt(p[2].trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("rooms.csv line " + lineNo + ": capacity must be a number, found '" + p[2] + "'");
        }

        boolean active = Boolean.parseBoolean(p[3].trim());
        return new Object[] { name, type, capacity, active };
    }
}