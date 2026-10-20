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

    // 1. Get all patients
    @GetMapping
    public List<Map<String, Object>> getPatients() {

        String sql = """
            SELECT P_ID, NAME, D_O_B, GENDER,
                   PHONE, BLOOD_GROUP, ADDRESS
            FROM patient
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
            FROM patient
            WHERE P_ID LIKE ? OR NAME LIKE ?
            ORDER BY P_ID
            """;

        String searchValue = "%" + query.trim() + "%";

        return jdbcTemplate.queryForList(
                sql,
                searchValue,
                searchValue
        );
    }

    // 3. Get patient by ID
    @GetMapping("/{id}")
    public List<Map<String, Object>> getPatientById(
            @PathVariable String id) {

        String sql = """
            SELECT P_ID, NAME, D_O_B, GENDER,
                   PHONE, BLOOD_GROUP, ADDRESS
            FROM patient
            WHERE P_ID = ?
            """;

        return jdbcTemplate.queryForList(sql, id);
    }

    // 4. Add a new patient
    @PostMapping
    public String addPatient(
            @RequestBody Map<String, String> patientData) {

        String id = patientData.get("P_ID");

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Patient ID is required."
            );
        }

        String sql = """
            INSERT INTO patient
            (P_ID, NAME, D_O_B, GENDER, PHONE, BLOOD_GROUP, ADDRESS)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        jdbcTemplate.update(
                sql,
                id.trim(),
                patientData.get("NAME"),
                patientData.get("D_O_B"),
                patientData.get("GENDER"),
                patientData.get("PHONE"),
                patientData.get("BLOOD_GROUP"),
                patientData.get("ADDRESS")
        );

        return "Patient added successfully.";
    }

    // 5. Update an existing patient
    @PutMapping("/{id}")
    public String updatePatient(
            @PathVariable String id,
            @RequestBody Map<String, String> patientData) {

        String sql = """
            UPDATE patient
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
                patientData.get("NAME"),
                patientData.get("D_O_B"),
                patientData.get("GENDER"),
                patientData.get("PHONE"),
                patientData.get("BLOOD_GROUP"),
                patientData.get("ADDRESS"),
                id
        );

        if (rows == 0) {
            throw new IllegalArgumentException(
                    "Patient not found."
            );
        }

        return "Patient updated successfully.";
    }

    // 6. Delete a patient
    @DeleteMapping("/{id}")
    public String deletePatient(@PathVariable String id) {

        String sql = """
            DELETE FROM patient
            WHERE P_ID = ?
            """;

        int rows = jdbcTemplate.update(sql, id);

        if (rows == 0) {
            throw new IllegalArgumentException(
                    "Patient not found."
            );
        }

        return "Patient deleted successfully.";
    }
}
