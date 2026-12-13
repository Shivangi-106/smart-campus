package com.smartcampus.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class TimetableLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TimetableLoader.class);
    private static final String CSV_PATH = "timetable/fixed-timetable.csv";
    private static final List<String> DAYS = List.of("MON", "TUE", "WED", "THU", "FRI", "SAT");
    private static final List<String> TYPES = List.of("LECTURE", "PRACTICAL", "BREAK");

    private final JdbcTemplate jdbc;

    // Lookup caches: name -> id (HashMap gives fast repeated lookups)
    private final Map<String, int[]> divisionCache = new HashMap<>();
    private final Map<String, Integer> subjectCache = new HashMap<>();
    private final Map<String, Integer> batchCache = new HashMap<>();

    public TimetableLoader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Integer existing = jdbc.queryForObject("SELECT COUNT(*) FROM timetable_session", Integer.class);
        if (existing != null && existing > 0) {
            log.info("Timetable already loaded ({} sessions). Skipping CSV import.", existing);
            return;
        }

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

        jdbc.batchUpdate(
                "INSERT INTO timetable_session "
                        + "(division_id, batch_id, subject_id, weekday, start_time, end_time, session_type) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                rows);

        log.info("Loaded {} timetable sessions from {}", rows.size(), CSV_PATH);
    }

    private Object[] parseLine(String line, int lineNo) {
        String[] p = line.split(",", -1);
        if (p.length < 7) {
            throw new IllegalStateException("CSV line " + lineNo + ": expected 7 columns but found " + p.length);
        }

        String divisionName = p[0].trim();
        int day = DAYS.indexOf(p[1].trim().toUpperCase()) + 1;
        String type = p[4].trim().toUpperCase();
        String subjectName = p[5].trim();
        String batchName = p[6].trim();

        if (day == 0) {
            throw new IllegalStateException("CSV line " + lineNo + ": unknown weekday '" + p[1] + "'");
        }
        if (!TYPES.contains(type)) {
            throw new IllegalStateException("CSV line " + lineNo + ": unknown session type '" + p[4] + "'");
        }

        int[] division = findDivision(divisionName, lineNo);
        Integer subjectId = type.equals("BREAK") ? null : findSubject(division[1], subjectName);
        Integer batchId = batchName.isEmpty() ? null : findBatch(division[0], batchName, lineNo);

        return new Object[] {
                division[0],
                batchId,
                subjectId,
                day,
                Time.valueOf(LocalTime.parse(p[2].trim())),
                Time.valueOf(LocalTime.parse(p[3].trim())),
                type
        };
    }

    // returns {divisionId, departmentId}
    private int[] findDivision(String name, int lineNo) {
        int[] cached = divisionCache.get(name);
        if (cached != null) {
            return cached;
        }
        List<Map<String, Object>> found = jdbc.queryForList(
                "SELECT id, department_id FROM division WHERE display_name = ?", name);
        if (found.isEmpty()) {
            throw new IllegalStateException("CSV line " + lineNo + ": division '" + name + "' not found");
        }
        int[] result = {
                ((Number) found.get(0).get("id")).intValue(),
                ((Number) found.get(0).get("department_id")).intValue()
        };
        divisionCache.put(name, result);
        return result;
    }

    private Integer findSubject(int departmentId, String name) {
        String key = departmentId + "|" + name;
        Integer cached = subjectCache.get(key);
        if (cached != null) {
            return cached;
        }
        jdbc.update("INSERT IGNORE INTO subject (department_id, name) VALUES (?, ?)", departmentId, name);
        Integer id = jdbc.queryForObject(
                "SELECT id FROM subject WHERE department_id = ? AND name = ?", Integer.class, departmentId, name);
        subjectCache.put(key, id);
        return id;
    }

    private Integer findBatch(int divisionId, String name, int lineNo) {
        String key = divisionId + "|" + name;
        Integer cached = batchCache.get(key);
        if (cached != null) {
            return cached;
        }
        List<Integer> found = jdbc.queryForList(
                "SELECT id FROM division_batch WHERE division_id = ? AND name = ?", Integer.class, divisionId, name);
        if (found.isEmpty()) {
            throw new IllegalStateException("CSV line " + lineNo + ": batch '" + name + "' not found for this division");
        }
        batchCache.put(key, found.get(0));
        return found.get(0);
    }
}