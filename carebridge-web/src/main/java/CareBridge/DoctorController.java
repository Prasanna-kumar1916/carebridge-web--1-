package CareBridge;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final JdbcTemplate jdbcTemplate;

    public DoctorController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 1. View all doctors
    @GetMapping
    public List<Map<String, Object>> getDoctors() {

        String sql = """
            SELECT D_ID, NAME, PHONE, QUALIFICATION, EXPERIENCE
            FROM doctor
            ORDER BY D_ID
            """;

        return jdbcTemplate.queryForList(sql);
    }

    // 2. Search doctors by ID or name
    @GetMapping("/search")
    public List<Map<String, Object>> searchDoctors(
            @RequestParam String query) {

        String sql = """
            SELECT D_ID, NAME, PHONE, QUALIFICATION, EXPERIENCE
            FROM doctor
            WHERE D_ID LIKE ? OR NAME LIKE ?
            ORDER BY D_ID
            """;

        String searchValue = "%" + query.trim() + "%";

        return jdbcTemplate.queryForList(
                sql, searchValue, searchValue);
    }

    // 3. Get one doctor by ID
    @GetMapping("/{id}")
    public List<Map<String, Object>> getDoctorById(
            @PathVariable String id) {

        String sql = """
            SELECT D_ID, NAME, PHONE, QUALIFICATION, EXPERIENCE
            FROM doctor
            WHERE D_ID = ?
            """;

        return jdbcTemplate.queryForList(sql, id);
    }

    // 4. Add doctor
    @PostMapping
    public String addDoctor(
            @RequestBody Map<String, String> doctorData) {

        String id = doctorData.get("D_ID");

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "Doctor ID is required.");
        }

        String sql = """
            INSERT INTO doctor
            (D_ID, NAME, PHONE, QUALIFICATION, EXPERIENCE)
            VALUES (?, ?, ?, ?, ?)
            """;

        jdbcTemplate.update(
                sql,
                id.trim(),
                doctorData.get("NAME"),
                doctorData.get("PHONE"),
                doctorData.get("QUALIFICATION"),
                doctorData.get("EXPERIENCE")
        );

        return "Doctor added successfully.";
    }

    // 5. Update doctor
    @PutMapping("/{id}")
    public String updateDoctor(
            @PathVariable String id,
            @RequestBody Map<String, String> doctorData) {

        String sql = """
            UPDATE doctor
            SET NAME = ?,
                PHONE = ?,
                QUALIFICATION = ?,
                EXPERIENCE = ?
            WHERE D_ID = ?
            """;

        int rows = jdbcTemplate.update(
                sql,
                doctorData.get("NAME"),
                doctorData.get("PHONE"),
                doctorData.get("QUALIFICATION"),
                doctorData.get("EXPERIENCE"),
                id
        );

        if (rows == 0) {
            throw new IllegalArgumentException(
                    "Doctor not found.");
        }

        return "Doctor updated successfully.";
    }

    // 6. Delete doctor
    @DeleteMapping("/{id}")
    public String deleteDoctor(@PathVariable String id) {

        String sql = """
            DELETE FROM doctor
            WHERE D_ID = ?
            """;

        int rows = jdbcTemplate.update(sql, id);

        if (rows == 0) {
            throw new IllegalArgumentException(
                    "Doctor not found.");
        }

        return "Doctor deleted successfully.";
    }
}
