package CareBridge;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/management")
public class DynamicManagementController {

    private final JdbcTemplate jdbcTemplate;

    public DynamicManagementController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final Map<String, List<String>> TABLES = Map.ofEntries(
        Map.entry("APPOINTMENT", List.of(
            "APPOINTMENT_ID", "P_ID", "STATUS",
            "APPOINTMENT_DATE", "APPOINTMENT_TIME", "PURPOSE"
        )),
        Map.entry("BED", List.of(
            "BED_NO", "BED_STATUS"
        )),
        Map.entry("BED_ALLOCATION", List.of(
            "ALLOCATION_ID", "BED_NO", "ADMIT_DATE",
            "DISCHARGE_DATE", "TIME", "P_ID", "ROOM_NO"
        )),
        Map.entry("BILL", List.of(
            "BILL_ID", "CONSULTATION_CHARGE", "P_ID",
            "MEDICINE_CHARGE", "ROOM_CHARGE",
            "OTHER_CHARGES", "SURGERY_CHARGE", "TOTAL_AMOUNT"
        )),
        Map.entry("DEPARTMENT", List.of(
            "DEPT_ID", "DEPT_NAME", "LOCATION", "PHONE"
        )),
        Map.entry("HOSPITAL", List.of(
            "S_NO", "ADMIT_DATE", "ADMIT_TIME",
            "BROUGHT_BY", "EMERGENCY_STATUS", "DISCHARGE_DATE"
        )),
        Map.entry("MEDICAL_REPORT", List.of(
            "REPORT_ID", "SYMPTOMS", "DIAGNOSIS",
            "TREATMENT", "DOCTOR_NOTE", "RECORD_DATA",
            "P_ID", "D_ID"
        )),
        Map.entry("MEDICINE", List.of(
            "MEDICINE_ID", "MEDICINE_NAME", "MANUFACTURE",
            "MEDICINE_TYPE", "PRICE", "STOCK"
        )),
        Map.entry("PAYMENT", List.of(
            "PAYMENT_ID", "PAYMENT_DATE",
            "PAYMENT_STATUS", "AMOUNT"
        )),
        Map.entry("PRESCRIPTION", List.of(
            "P_ID", "PRESCRIPTION_ID", "INSTRUCTION", "D_ID"
        )),
        Map.entry("PRESCRIPTION_ITEMS", List.of(
            "DOSAGE", "FREQUENCY", "DURATION",
            "QUANTITY", "PRESCRIPTION_ID", "MEDICINE_ID"
        )),
        Map.entry("ROOM", List.of(
            "ROOM_STATUS", "DAILY_CHARGES", "FLOOR",
            "TYPE", "ROOM_NO"
        )),
        Map.entry("STAFF", List.of(
            "STAFF_ID", "NAME", "QUALIFICATION", "PHONE"
        )),
        Map.entry("SURGURY", List.of(
            "SURGERY_ID", "NAME", "TYPE", "STATUS",
            "COST", "P_ID", "D_ID", "DOCTOR_NOTE", "DATE"
        )),
        Map.entry("VISIT", List.of(
            "visit_id", "p_id", "visit_date", "purpose", "d_id"
        ))
    );

    @GetMapping("/tables")
    public List<String> getTables() {
        return new ArrayList<>(TABLES.keySet());
    }

    @GetMapping("/{table}")
    public List<Map<String, Object>> getRecords(
            @PathVariable String table,
            @RequestParam(required = false) String search) {

        String tableName = getAllowedTable(table);
        List<String> columns = TABLES.get(tableName);

        StringBuilder sql = new StringBuilder("SELECT * FROM `")
                .append(tableName)
                .append("`");

        List<Object> params = new ArrayList<>();

        if (search != null && !search.isBlank()) {
            sql.append(" WHERE ");

            for (int i = 0; i < columns.size(); i++) {
                if (i > 0) {
                    sql.append(" OR ");
                }

                sql.append("CAST(`")
                   .append(columns.get(i))
                   .append("` AS CHAR) LIKE ?");
                
                params.add("%" + search.trim() + "%");
            }
        }

        sql.append(" LIMIT 500");

        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }

    @PostMapping("/{table}")
    public Map<String, Object> addRecord(
            @PathVariable String table,
            @RequestBody Map<String, Object> data) {

        String tableName = getAllowedTable(table);
        List<String> columns = TABLES.get(tableName);

        Map<String, Object> values = new LinkedHashMap<>();

        for (String column : columns) {
            if (data.containsKey(column)) {
                values.put(column, data.get(column));
            }
        }

        if (values.isEmpty()) {
            throw new IllegalArgumentException("No valid fields supplied.");
        }

        String columnSql = String.join(", ",
                values.keySet().stream()
                        .map(c -> "`" + c + "`")
                        .toList());

        String placeholders = String.join(", ",
                Collections.nCopies(values.size(), "?"));

        String sql = "INSERT INTO `" + tableName + "` (" +
                columnSql + ") VALUES (" + placeholders + ")";

        jdbcTemplate.update(sql, values.values().toArray());

        return Map.of("message", "Record added successfully.");
    }

    @PutMapping("/{table}")
    public Map<String, Object> updateRecord(
            @PathVariable String table,
            @RequestBody Map<String, Object> request) {

        String tableName = getAllowedTable(table);
        List<String> columns = TABLES.get(tableName);

        Object keyObject = request.get("key");
        Object valuesObject = request.get("values");

        if (!(keyObject instanceof Map<?, ?> key)
                || !(valuesObject instanceof Map<?, ?> rawValues)) {
            throw new IllegalArgumentException(
                    "Request must contain key and values objects.");
        }

        Map<String, Object> values = new LinkedHashMap<>();

        for (String column : columns) {
            if (rawValues.containsKey(column)) {
                values.put(column, rawValues.get(column));
            }
        }

        if (values.isEmpty() || key.isEmpty()) {
            throw new IllegalArgumentException(
                    "Key and update values are required.");
        }

        List<String> keyColumns = getPrimaryKeyColumns(tableName);

        if (keyColumns.isEmpty() || !key.keySet().containsAll(keyColumns)) {
            throw new IllegalArgumentException(
                    "Complete primary key is required.");
        }

        String setClause = String.join(", ",
                values.keySet().stream()
                        .map(c -> "`" + c + "` = ?")
                        .toList());

        String whereClause = String.join(" AND ",
                keyColumns.stream()
                        .map(c -> "`" + c + "` = ?")
                        .toList());

        List<Object> params = new ArrayList<>(values.values());

        for (String column : keyColumns) {
            params.add(key.get(column));
        }

        String sql = "UPDATE `" + tableName + "` SET " +
                setClause + " WHERE " + whereClause;

        int updated = jdbcTemplate.update(sql, params.toArray());

        return Map.of("message",
                updated > 0 ? "Record updated successfully."
                            : "No matching record found.");
    }

    @DeleteMapping("/{table}")
    public Map<String, Object> deleteRecord(
            @PathVariable String table,
            @RequestBody Map<String, Object> key) {

        String tableName = getAllowedTable(table);
        List<String> keyColumns = getPrimaryKeyColumns(tableName);

        if (keyColumns.isEmpty() || !key.keySet().containsAll(keyColumns)) {
            throw new IllegalArgumentException(
                    "Complete primary key is required.");
        }

        String whereClause = String.join(" AND ",
                keyColumns.stream()
                        .map(c -> "`" + c + "` = ?")
                        .toList());

        List<Object> params = new ArrayList<>();

        for (String column : keyColumns) {
            params.add(key.get(column));
        }

        String sql = "DELETE FROM `" + tableName +
                "` WHERE " + whereClause;

        int deleted = jdbcTemplate.update(sql, params.toArray());

        return Map.of("message",
                deleted > 0 ? "Record deleted successfully."
                            : "No matching record found.");
    }

    private String getAllowedTable(String table) {
        return TABLES.keySet().stream()
                .filter(t -> t.equalsIgnoreCase(table))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("Table not allowed."));
    }

    private List<String> getPrimaryKeyColumns(String table) {
        List<String> primaryKeys = jdbcTemplate.execute(
                (org.springframework.jdbc.core.ConnectionCallback<List<String>>) connection -> {

                    List<String> keys = new ArrayList<>();

                    try (var rs = connection.getMetaData()
                            .getPrimaryKeys(connection.getCatalog(), null, table)) {

                        while (rs.next()) {
                            keys.add(rs.getString("COLUMN_NAME"));
                        }
                    }

                    keys.sort(Comparator.comparingInt(
                            column -> getKeySequence(connection, table, column)));

                    return keys;
                });

        return primaryKeys == null ? List.of() : primaryKeys;
    }

    private int getKeySequence(
            java.sql.Connection connection,
            String table,
            String column) {

        try (var rs = connection.getMetaData()
                .getPrimaryKeys(connection.getCatalog(), null, table)) {

            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("COLUMN_NAME"))) {
                    return rs.getInt("KEY_SEQ");
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return Integer.MAX_VALUE;
    }
}