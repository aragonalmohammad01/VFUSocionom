package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class AdminStudentRepository {
    private final JdbcClient jdbc;

    AdminStudentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<AdminStudentService.Student> students() {
        return jdbc.sql("""
                SELECT p.email, p.full_name, p.birth_year, p.phone_number,
                       r.name AS region, a.id IS NOT NULL AS registered,
                       a.submitted_at IS NOT NULL AS submitted,
                       sp.place_id IS NOT NULL AS placed
                FROM student_profiles p
                LEFT JOIN student_applications a ON a.student_email = p.email
                LEFT JOIN study_regions r ON r.id = a.region_id
                LEFT JOIN student_placements sp ON sp.application_id = a.id
                ORDER BY p.full_name, p.email
                """).query((rs, row) -> new AdminStudentService.Student(
                rs.getString("email"), rs.getString("full_name"), rs.getInt("birth_year"),
                rs.getString("phone_number"), rs.getString("region"), rs.getBoolean("registered"),
                rs.getBoolean("submitted"), rs.getBoolean("placed"))).list();
    }

    Optional<AdminStudentService.Detail> detail(String email) {
        return jdbc.sql("""
                SELECT p.email, p.full_name, p.birth_year, p.phone_number,
                       r.name AS region, a.id AS application_id, a.personal_letter,
                       a.submitted_at IS NOT NULL AS submitted, u.name AS placement
                FROM student_profiles p
                LEFT JOIN student_applications a ON a.student_email = p.email
                LEFT JOIN study_regions r ON r.id = a.region_id
                LEFT JOIN student_placements sp ON sp.application_id = a.id
                LEFT JOIN places pl ON pl.id = sp.place_id
                LEFT JOIN units u ON u.id = pl.unit_id
                WHERE p.email = :email
                """).param("email", email).query((rs, row) -> {
            long applicationId = rs.getLong("application_id");
            var choices = rs.wasNull() ? List.<AdminStudentService.Choice>of() : choices(applicationId);
            return new AdminStudentService.Detail(
                    rs.getString("email"), rs.getString("full_name"), rs.getInt("birth_year"),
                    rs.getString("phone_number"), rs.getString("region"),
                    rs.getString("personal_letter"), rs.getBoolean("submitted"),
                    rs.getString("placement"), choices);
        }).optional();
    }

    private List<AdminStudentService.Choice> choices(long applicationId) {
        return jdbc.sql("""
                SELECT p.priority, u.name, m.name AS municipality
                FROM student_preferences p
                JOIN units u ON u.id = p.unit_id
                JOIN municipalities m ON m.id = u.municipality_id
                WHERE p.application_id = :application ORDER BY p.priority
                """).param("application", applicationId)
                .query(AdminStudentService.Choice.class).list();
    }

    void add(String email, String name, int birthYear, String passwordHash) {
        jdbc.sql("INSERT INTO portal_accounts (email, role, password_hash) VALUES (:email, 'STUDENT', :hash)")
                .param("email", email).param("hash", passwordHash).update();
        jdbc.sql("""
                INSERT INTO student_profiles (email, full_name, birth_year)
                VALUES (:email, :name, :birthYear)
                """).param("email", email).param("name", name).param("birthYear", birthYear).update();
    }

    boolean exists(String email) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM student_profiles WHERE email = :email)")
                .param("email", email).query(Boolean.class).single();
    }

    void delete(String email) {
        jdbc.sql("""
                DELETE FROM student_placements WHERE application_id IN
                (SELECT id FROM student_applications WHERE student_email = :email)
                """).param("email", email).update();
        jdbc.sql("DELETE FROM portal_accounts WHERE email = :email AND role = 'STUDENT'")
                .param("email", email).update();
    }

    int deleteAll() {
        jdbc.sql("DELETE FROM student_placements").update();
        return jdbc.sql("DELETE FROM portal_accounts WHERE role = 'STUDENT'").update();
    }
}
