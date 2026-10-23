package CareBridge;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/management")
public class DynamicManagementController {

    private final JdbcTemplate jdbcTemplate;

    public DynamicManagementController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /*
     * Supported database tables and their columns.
     * Patient and Doctor have separate controllers.
     */

    private static final Map<String, List<String>> TABLES =
            createTableDefinitions();

    private static Map<String, List<String>> createTableDefinitions() {

        Map<String, List<String>> tables = new LinkedHashMap<>();

        tables.put("appointment", List.of(
                "APPOINTMENT_ID", "P_ID", "STATUS",
                "APPOINTMENT_DATE", "APPOINTMENT_TIME", "PURPOSE"
        ));

        tables.put("bed", List.of(
                "BED_NO", "BED_STATUS"
        ));

        tables.put("bed_allocation", List.of(
                "ALLOCATION_ID", "BED_NO", "ADMIT_DATE",
                "DISCHARGE_DATE", "TIME", "P_ID", "ROOM_NO"
        ));

        tables.put("bill", List.of(
                "BILL_ID", "CONSULTATION_CHARGE", "P_ID",
                "MEDICINE_CHARGE", "ROOM_CHARGE", "OTHER_CHARGES",
                "SURGERY_CHARGE", "TOTAL_AMOUNT"
        ));

        tables.put("department", List.of(
                "DEPT_ID", "DEPT_NAME", "LOCATION", "PHONE"
        ));

        tables.put("hospital", List.of(
                "S_NO", "ADMIT_DATE", "ADMIT_TIME", "BROUGHT_BY",
                "EMERGENCY_STATUS", "DISCHARGE_DATE"
        ));

        tables.put("medical_report", List.of(
                "REPORT_ID", "SYMPTOMS", "DIAGNOSIS", "TREATMENT",
                "DOCTOR_NOTE", "RECORD_DATA", "P_ID", "D_ID"
        ));

        tables.put("medicine", List.of(
                "MEDICINE_ID", "MEDICINE_NAME", "MANUFACTURE",
                "MEDICINE_TYPE", "PRICE", "STOCK"
        ));

        tables.put("payment", List.of(
                "PAYMENT_ID", "PAYMENT_DATE",
                "PAYMENT_STATUS", "AMOUNT"
        ));

        tables.put("prescription", List.of(
                "P_ID", "PRESCRIPTION_ID", "INSTRUCTION", "D_ID"
        ));

        tables.put("prescription_items", List.of(
                "DOSAGE", "FREQUENCY", "DURATION", "QUANTITY",
                "PRESCRIPTION_ID", "MEDICINE_ID"
        ));

        tables.put("room", List.of(
                "ROOM_STATUS", "DAILY_CHARGES", "FLOOR",
                "TYPE", "ROOM_NO"
        ));

        tables.put("staff", List.of(
                "STAFF_ID", "NAME", "QUALIFICATION", "PHONE"
        ));

        tables.put("surgury", List.of(
                "SURGERY_ID", "NAME", "TYPE", "STATUS", "COST",
                "P_ID", "D_ID", "DOCTOR_NOTE", "DATE"
        ));

        tables.put("visit", List.of(
                "visit_id", "p_id", "visit_date", "purpose", "d_id"
        ));

        return tables;
    }

    /*
     * Primary-key definitions.
     * prescription_items uses a composite primary key.
     */

    private static final Map<String, List<String>> PRIMARY_KEYS =
            createPrimaryKeyDefinitions();

    private static Map<String, List<String>> createPrimaryKeyDefinitions() {

        Map<String, List<String>> keys = new LinkedHashMap<>();

        keys.put("appointment", List.of("APPOINTMENT_ID"));
        keys.put("bed", List.of("BED_NO"));
        keys.put("bed_allocation", List.of("ALLOCATION_ID"));
        keys.put("bill", List.of("BILL_ID"));
        keys.put("department", List.of("DEPT_ID"));
        keys.put("hospital", List.of("S_NO"));
        keys.put("medical_report", List.of("REPORT_ID"));
        keys.put("medicine", List.of("MEDICINE_ID"));
        keys.put("payment", List.of("PAYMENT_ID"));
        keys.put("prescription", List.of("PRESCRIPTION_ID"));
        keys.put("prescription_items",
                List.of("PRESCRIPTION_ID", "MEDICINE_ID"));
        keys.put("room", List.of("ROOM_NO"));
        keys.put("staff", List.of("STAFF_ID"));
        keys.put("surgury", List.of("SURGERY_ID"));
        keys.put("visit", List.of("visit_id"));

        return keys;
    }

    // GET: Return all supported tables
    @GetMapping("/tables")
    public List<String> getTables() {
        return new ArrayList<>(TABLES.keySet());
    }

    // GET: Return records, optionally filtered by search text
    @GetMapping("/{table}")
    public List<Map<String, Object>> getRecords(
            @PathVariable String table,
            @RequestParam(required = false) String search) {

        String tableName = getAllowedTable(table);
        List<String> columns = TABLES.get(tableName);

        StringBuilder sql = new StringBuilder(
                "SELECT * FROM `" + tableName + "`"
        );

        List<Object> parameters = new ArrayList<>();

        if (search != null && !search.isBlank()) {

            sql.append(" WHERE ");

            for (int i = 0; i < columns.size(); i++) {

                if (i > 0) {
                    sql.append(" OR ");
                }

                sql.append("CAST(`")
                   .append(columns.get(i))
                   .append("` AS CHAR) LIKE ?");

                parameters.add("%" + search.trim() + "%");
            }
        }

        sql.append(" LIMIT 500");

        try {
            return jdbcTemplate.queryForList(
                    sql.toString(),
                    parameters.toArray()
            );
        } catch (DataAccessException ex) {
            throw databaseError(ex);
        }
    }

    // POST: Add a new record
    @PostMapping("/{table}")
    public Map<String, Object> addRecord(
            @PathVariable String table,
            @RequestBody Map<String, Object> record) {

        String tableName = getAllowedTable(table);
        List<String> columns = TABLES.get(tableName);

        if (record == null || record.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide record data."
            );
        }

        Map<String, Object> values =
                filterAllowedColumns(columns, record);

        if (values.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No valid columns were provided."
            );
        }

        String columnSql = values.keySet()
                .stream()
                .map(column -> "`" + column + "`")
                .collect(Collectors.joining(", "));

        String placeholders = values.keySet()
                .stream()
                .map(column -> "?")
                .collect(Collectors.joining(", "));

        String sql = "INSERT INTO `" + tableName + "` ("
                + columnSql + ") VALUES (" + placeholders + ")";

        try {
            int affected = jdbcTemplate.update(
                    sql,
                    values.values().toArray()
            );

            if (affected != 1) {
                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Record was not added."
                );
            }

            return Map.of(
                    "success", true,
                    "message", "Record added successfully."
            );

        } catch (DataAccessException ex) {
            throw databaseError(ex);
        }
    }

    // PUT: Update an existing record using its primary key
    @PutMapping("/{table}")
    public Map<String, Object> updateRecord(
            @PathVariable String table,
            @RequestBody Map<String, Object> request) {

        String tableName = getAllowedTable(table);

        if (request == null || request.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide the primary key and updated values."
            );
        }

        List<String> primaryKeys = PRIMARY_KEYS.get(tableName);

        if (primaryKeys == null || primaryKeys.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Primary key is not configured for this table."
            );
        }

        Map<String, Object> record =
                filterAllowedColumns(TABLES.get(tableName), request);

        for (String key : primaryKeys) {
            if (!containsKeyIgnoreCase(record, key)
                    || record.get(findKeyIgnoreCase(record, key)) == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Primary key is required: " + key
                );
            }
        }

        List<String> updateColumns = record.keySet()
                .stream()
                .filter(column -> primaryKeys.stream()
                        .noneMatch(key -> key.equalsIgnoreCase(column)))
                .toList();

        if (updateColumns.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide at least one field to update."
            );
        }

        String setClause = updateColumns.stream()
                .map(column -> "`" + column + "` = ?")
                .collect(Collectors.joining(", "));

        String whereClause = primaryKeys.stream()
                .map(key -> "`" + key + "` = ?")
                .collect(Collectors.joining(" AND "));

        String sql = "UPDATE `" + tableName + "` SET "
                + setClause + " WHERE " + whereClause;

        List<Object> parameters = new ArrayList<>();

        for (String column : updateColumns) {
            parameters.add(record.get(column));
        }

        for (String key : primaryKeys) {
            parameters.add(record.get(findKeyIgnoreCase(record, key)));
        }

        try {
            int affected = jdbcTemplate.update(
                    sql,
                    parameters.toArray()
            );

            if (affected == 0) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Record not found. No changes were made."
                );
            }

            return Map.of(
                    "success", true,
                    "message", "Record updated successfully."
            );

        } catch (DataAccessException ex) {
            throw databaseError(ex);
        }
    }

    // DELETE: Delete one record using its primary key
    @DeleteMapping("/{table}")
    public Map<String, Object> deleteRecord(
            @PathVariable String table,
            @RequestBody Map<String, Object> request) {

        String tableName = getAllowedTable(table);

        if (request == null || request.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide the primary key."
            );
        }

        List<String> primaryKeys = PRIMARY_KEYS.get(tableName);

        if (primaryKeys == null || primaryKeys.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Primary key is not configured for this table."
            );
        }

        for (String key : primaryKeys) {
            if (!containsKeyIgnoreCase(request, key)
                    || request.get(findKeyIgnoreCase(request, key)) == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Primary key is required: " + key
                );
            }
        }

        String whereClause = primaryKeys.stream()
                .map(key -> "`" + key + "` = ?")
                .collect(Collectors.joining(" AND "));

        String sql = "DELETE FROM `" + tableName
                + "` WHERE " + whereClause;

        List<Object> parameters = new ArrayList<>();

        for (String key : primaryKeys) {
            parameters.add(request.get(findKeyIgnoreCase(request, key)));
        }

        try {
            int affected = jdbcTemplate.update(
                    sql,
                    parameters.toArray()
            );

            if (affected == 0) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Record not found."
                );
            }

            return Map.of(
                    "success", true,
                    "message", "Record deleted successfully."
            );

        } catch (DataAccessException ex) {
            throw databaseError(ex);
        }
    }

    // Keep only columns belonging to the selected table.
    // Also normalize column names to the configured spelling.
    private Map<String, Object> filterAllowedColumns(
            List<String> allowedColumns,
            Map<String, Object> input) {

        Map<String, Object> result = new LinkedHashMap<>();

        for (String allowed : allowedColumns) {
            String inputKey = findKeyIgnoreCase(input, allowed);

            if (inputKey != null) {
                result.put(allowed, input.get(inputKey));
            }
        }

        return result;
    }

    private boolean containsKeyIgnoreCase(
            Map<String, Object> map,
            String key) {

        return findKeyIgnoreCase(map, key) != null;
    }

    private String findKeyIgnoreCase(
            Map<String, Object> map,
            String key) {

        return map.keySet()
                .stream()
                .filter(existing -> existing.equalsIgnoreCase(key))
                .findFirst()
                .orElse(null);
    }

    // Only allow configured table names.
    private String getAllowedTable(String table) {

        return TABLES.keySet()
                .stream()
                .filter(name -> name.equalsIgnoreCase(table))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Table not allowed: " + table
                ));
    }

    private ResponseStatusException databaseError(
            DataAccessException ex) {

        // Detailed database errors remain in the server logs.
        System.err.println("Dynamic management database error: "
                + ex.getMessage());

        return new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Database operation failed. Check the server logs."
        );
    }
}
