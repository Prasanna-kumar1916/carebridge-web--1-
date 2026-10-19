package CareBridge;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final JdbcTemplate jdbcTemplate;

    public PatientController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 1. View all patients
    @GetMapping
    public List<Map<String, Object>> getPatients() {

        String sql = """
            SELECT P_ID, NAME, D_O_B, GENDER,
                   PHONE, BLOOD_GROUP, ADDRESS
            FROM PATIENT
            ORDER BY P_ID
            """;

        return jdbcTemplate.queryForList(sql);
    }

    // 2. Search patients by ID or name
    @GetMapping("/search")
    public List<Map<String, Object>> searchPatients(
            @RequestParam String query) {

        String sql = """
            SELECT P_ID, NAME, D_O_B, GENDER,
                   PHONE, BLOOD_GROUP, ADDRESS
            FROM PATIENT
            WHERE P_ID LIKE ? OR NAME LIKE ?
            ORDER BY P_ID
            """;

        String searchValue = "%" + query.trim() + "%";

        return jdbcTemplate.queryForList(
                sql, searchValue, searchValue);
    }

    // 3. Select one patient by ID
    @GetMapping("/{id}")
    public List<Map<String, Object>> getPatientById(
            @PathVariable String id) {

        String sql = """
            SELECT P_ID, NAME, D_O_B, GENDER,
                   PHONE, BLOOD_GROUP, ADDRESS
            FROM PATIENT
            WHERE P_ID = ?
            """;

        return jdbcTemplate.queryForList(sql, id);
    }

    // 4. Add a patient
    @PostMapping
    public String addPatient(@RequestBody Map<String, String> patient) {

        String id = patient.get("P_ID");

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Patient ID is required.");
        }

        String sql = """
            INSERT INTO PATIENT
            (P_ID, NAME, D_O_B, GENDER, PHONE, BLOOD_GROUP, ADDRESS)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        jdbcTemplate.update(
                sql,
                id.trim(),
                patient.get("NAME"),
                patient.get("D_O_B"),
                patient.get("GENDER"),
                patient.get("PHONE"),
                patient.get("BLOOD_GROUP"),
                patient.get("ADDRESS")
        );

        return "Patient added successfully.";
    }

    // 5. Edit an existing patient
    @PutMapping("/{id}")
    public String updatePatient(
            @PathVariable String id,
            @RequestBody Map<String, String> patient) {

        String sql = """
            UPDATE PATIENT
            SET NAME = ?,
                D_O_B = ?,
                GENDER = ?,
                PHONE = ?,
                BLOOD_GROUP = ?,
                ADDRESS = ?
            WHERE P_ID = ?
            """;

        int rows = jdbcTemplate.update(
                sql,
                patient.get("NAME"),
                patient.get("D_O_B"),
                patient.get("GENDER"),
                patient.get("PHONE"),
                patient.get("BLOOD_GROUP"),
                patient.get("ADDRESS"),
                id
        );

        if (rows == 0) {
            throw new IllegalArgumentException(
                    "Patient not found.");
        }

        return "Patient updated successfully.";
    }

    // 6. Delete a patient
    @DeleteMapping("/{id}")
    public String deletePatient(@PathVariable String id) {

        String sql = "DELETE FROM PATIENT WHERE P_ID = ?";

        int rows = jdbcTemplate.update(sql, id);

        if (rows == 0) {
            throw new IllegalArgumentException(
                    "Patient not found.");
        }

        return "Patient deleted successfully.";
    }
}