package CareBridge;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/management")
public class DynamicManagementController {

    private final JdbcTemplate jdbcTemplate;

    public DynamicManagementController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /*
     * Database table names and their actual column names.
     * Patient and Doctor have separate controllers.
     */

    private static final Map<String, List<String>> TABLES =
            createTableDefinitions();

    private static Map<String, List<String>> createTableDefinitions() {

        Map<String, List<String>> tables = new LinkedHashMap<>();

        tables.put("appointment", List.of(
                "APPOINTMENT_ID",
                "P_ID",
                "STATUS",
                "APPOINTMENT_DATE",
                "APPOINTMENT_TIME",
                "PURPOSE"
        ));

        tables.put("bed", List.of(
                "BED_NO",
                "BED_STATUS"
        ));

        tables.put("bed_allocation", List.of(
                "ALLOCATION_ID",
                "BED_NO",
                "ADMIT_DATE",
                "DISCHARGE_DATE",
                "TIME",
                "P_ID",
                "ROOM_NO"
        ));

        tables.put("bill", List.of(
                "BILL_ID",
                "CONSULTATION_CHARGE",
                "P_ID",
                "MEDICINE_CHARGE",
                "ROOM_CHARGE",
                "OTHER_CHARGES",
                "SURGERY_CHARGE",
                "TOTAL_AMOUNT"
        ));

        tables.put("department", List.of(
                "DEPT_ID",
                "DEPT_NAME",
                "LOCATION",
                "PHONE"
        ));

        tables.put("hospital", List.of(
                "S_NO",
                "ADMIT_DATE",
                "ADMIT_TIME",
                "BROUGHT_BY",
                "EMERGENCY_STATUS",
                "DISCHARGE_DATE"
        ));

        tables.put("medical_report", List.of(
                "REPORT_ID",
                "SYMPTOMS",
                "DIAGNOSIS",
                "TREATMENT",
                "DOCTOR_NOTE",
                "RECORD_DATA",
                "P_ID",
                "D_ID"
        ));

        tables.put("medicine", List.of(
                "MEDICINE_ID",
                "MEDICINE_NAME",
                "MANUFACTURE",
                "MEDICINE_TYPE",
                "PRICE",
                "STOCK"
        ));

        tables.put("payment", List.of(
                "PAYMENT_ID",
                "PAYMENT_DATE",
                "PAYMENT_STATUS",
                "AMOUNT"
        ));

        tables.put("prescription", List.of(
                "P_ID",
                "PRESCRIPTION_ID",
                "INSTRUCTION",
                "D_ID"
        ));

        tables.put("prescription_items", List.of(
                "DOSAGE",
                "FREQUENCY",
                "DURATION",
                "QUANTITY",
                "PRESCRIPTION_ID",
                "MEDICINE_ID"
        ));

        tables.put("room", List.of(
                "ROOM_STATUS",
                "DAILY_CHARGES",
                "FLOOR",
                "TYPE",
                "ROOM_NO"
        ));

        tables.put("staff", List.of(
                "STAFF_ID",
                "NAME",
                "QUALIFICATION",
                "PHONE"
        ));

        tables.put("surgury", List.of(
                "SURGERY_ID",
                "NAME",
                "TYPE",
                "STATUS",
                "COST",
                "P_ID",
                "D_ID",
                "DOCTOR_NOTE",
                "DATE"
        ));

        tables.put("visit", List.of(
                "visit_id",
                "p_id",
                "visit_date",
                "purpose",
                "d_id"
        ));

        return tables;
    }

    // 1. Get all supported table names
    @GetMapping("/tables")
    public List<String> getTables() {
        return new ArrayList<>(TABLES.keySet());
    }

    // 2. Get records from a selected table, with optional search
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

        // Search across the known columns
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

        return jdbcTemplate.queryForList(
                sql.toString(),
                parameters.toArray()
        );
    }

    // Read-only API: no POST, PUT or DELETE endpoints.

    // 3. Allow only the table names defined above
    private String getAllowedTable(String table) {

        return TABLES.keySet()
                .stream()
                .filter(name -> name.equalsIgnoreCase(table))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Table not allowed: " + table
                        )
                );
    }
}
