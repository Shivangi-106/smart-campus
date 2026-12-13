package com.smartcampus.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class RoomPreferenceLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RoomPreferenceLoader.class);
    private static final String CSV_PATH = "data/room-preferences.csv";

    private final JdbcTemplate jdbc;

    public RoomPreferenceLoader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // Lookup maps (name -> id) so every CSV line is matched instantly
        Map<String, Integer> divisions = new HashMap<>();
        jdbc.query("SELECT id, display_name FROM division",
                rs -> { divisions.put(rs.getString("display_name"), rs.getInt("id")); });

        Map<String, Integer> batches = new HashMap<>();
        jdbc.query("SELECT id, division_id, name FROM division_batch",
                rs -> { batches.put(rs.getInt("division_id") + "|" + rs.getString("name"), rs.getInt("id")); });

        Map<String, Integer> rooms = new HashMap<>();
        jdbc.query("SELECT id, name FROM room",
                rs -> { rooms.put(rs.getString("name"), rs.getInt("id")); });

        // Read and check the whole file first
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
                rows.add(parseLine(line, lineNo, divisions, batches, rooms));
            }
        }

        // Only now replace the old preferences with the file's contents
        jdbc.update("DELETE FROM room_preference");
        jdbc.batchUpdate(
                "INSERT INTO room_preference (division_id, batch_id, room_id, priority) VALUES (?, ?, ?, ?)",
                rows);

        log.info("Loaded {} room preferences from {}", rows.size(), CSV_PATH);
    }

    private Object[] parseLine(String line, int lineNo, Map<String, Integer> divisions,
            Map<String, Integer> batches, Map<String, Integer> rooms) {
        String[] p = line.split(",", -1);
        if (p.length < 4) {
            throw new IllegalStateException(
                    "room-preferences.csv line " + lineNo + ": expected 4 columns but found " + p.length);
        }

        String divisionName = p[0].trim();
        String batchName = p[1].trim();
        String roomName = p[2].trim();

        Integer divisionId = divisions.get(divisionName);
        if (divisionId == null) {
            throw new IllegalStateException(
                    "room-preferences.csv line " + lineNo + ": division '" + divisionName + "' not found");
        }

        Integer batchId = null;
        if (!batchName.isEmpty()) {
            batchId = batches.get(divisionId + "|" + batchName);
            if (batchId == null) {
                throw new IllegalStateException("room-preferences.csv line " + lineNo + ": batch '" + batchName
                        + "' not found for " + divisionName);
            }
        }

        Integer roomId = rooms.get(roomName);
        if (roomId == null) {
            throw new IllegalStateException(
                    "room-preferences.csv line " + lineNo + ": room '" + roomName + "' not found in rooms.csv");
        }

        int priority;
        try {
            priority = Integer.parseInt(p[3].trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "room-preferences.csv line " + lineNo + ": priority must be a number, found '" + p[3] + "'");
        }

        return new Object[] { divisionId, batchId, roomId, priority };
    }
}