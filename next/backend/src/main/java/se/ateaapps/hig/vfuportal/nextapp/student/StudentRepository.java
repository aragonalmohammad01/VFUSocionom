package se.ateaapps.hig.vfuportal.nextapp.student;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static se.ateaapps.hig.vfuportal.nextapp.student.StudentService.*;

@Repository
class StudentRepository {
    private final JdbcClient jdbc;

    StudentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<Profile> profile(String email, boolean lock) {
        String query = "SELECT email, full_name, birth_year, phone_number FROM student_profiles WHERE email = :email";
        return jdbc.sql(lock ? query + " FOR UPDATE" : query).param("email", email)
                .query(Profile.class).optional();
    }

    Optional<Application> application(String email) {
        return jdbc.sql("""
                SELECT a.id, a.region_id, r.name AS region, a.personal_letter,
                       a.submitted_at IS NOT NULL AS submitted,
                       EXISTS (SELECT 1 FROM application_attachments f WHERE f.application_id = a.id) AS has_attachment,
                       EXISTS (SELECT 1 FROM student_placements p WHERE p.application_id = a.id) AS locked
                FROM student_applications a JOIN study_regions r ON r.id = a.region_id
                WHERE a.student_email = :email
                """).param("email", email).query(Application.class).optional();
    }

    List<Region> regions() {
        return jdbc.sql("SELECT id, name FROM study_regions ORDER BY name").query(Region.class).list();
    }

    boolean regionExists(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM study_regions WHERE id = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    long register(String email, long regionId, String phone, String letter) {
        jdbc.sql("UPDATE student_profiles SET phone_number = :phone WHERE email = :email")
                .param("phone", phone).param("email", email).update();
        return jdbc.sql("""
                INSERT INTO student_applications (student_email, region_id, personal_letter)
                VALUES (:email, :region, :letter) RETURNING id
                """).param("email", email).param("region", regionId).param("letter", letter)
                .query(Long.class).single();
    }

    List<Unit> units(long regionId) {
        return jdbc.sql("""
                SELECT u.id, u.name, m.name AS municipality, u.description
                FROM units u JOIN municipalities m ON m.id = u.municipality_id
                JOIN region_municipalities rm ON rm.municipality_id = m.id
                WHERE rm.region_id = :region AND EXISTS (
                    SELECT 1 FROM places p WHERE p.unit_id = u.id AND NOT p.reserved
                    AND NOT EXISTS (SELECT 1 FROM student_placements s WHERE s.place_id = p.id)
                )
                ORDER BY u.name, u.id
                """).param("region", regionId).query(Unit.class).list();
    }

    int maxPreferences() {
        return jdbc.sql("SELECT max_preferences FROM application_settings WHERE singleton")
                .query(Integer.class).single();
    }

    void updateMaxPreferences(int max) {
        jdbc.sql("UPDATE application_settings SET max_preferences = :max WHERE singleton")
                .param("max", max).update();
    }

    void submit(long applicationId, List<Long> choices) {
        for (int index = 0; index < choices.size(); index++) {
            jdbc.sql("""
                    INSERT INTO student_preferences (application_id, priority, unit_id)
                    VALUES (:application, :priority, :unit)
                    """).param("application", applicationId).param("priority", index + 1)
                    .param("unit", choices.get(index)).update();
        }
        jdbc.sql("UPDATE student_applications SET submitted_at = now() WHERE id = :application")
                .param("application", applicationId).update();
    }

    List<Preference> preferences(long applicationId) {
        return jdbc.sql("""
                SELECT p.priority, u.name, m.name AS municipality
                FROM student_preferences p JOIN units u ON u.id = p.unit_id
                JOIN municipalities m ON m.id = u.municipality_id
                WHERE p.application_id = :application ORDER BY p.priority
                """).param("application", applicationId).query(Preference.class).list();
    }

    Optional<Placement> publishedPlacement(long applicationId) {
        return jdbc.sql("""
                SELECT p.id AS place_id, u.name, m.name AS municipality
                FROM student_placements s JOIN places p ON p.id = s.place_id
                JOIN units u ON u.id = p.unit_id JOIN municipalities m ON m.id = u.municipality_id
                WHERE s.application_id = :application AND s.published_at <= now()
                """).param("application", applicationId).query(Placement.class).optional();
    }

    List<Supervisor> supervisors(long placeId) {
        return jdbc.sql("SELECT full_name, email FROM place_supervisors WHERE place_id = :place ORDER BY full_name")
                .param("place", placeId).query(Supervisor.class).list();
    }

    void updateLetter(long id, String letter) {
        jdbc.sql("UPDATE student_applications SET personal_letter = :letter WHERE id = :id")
                .param("id", id).param("letter", letter).update();
    }

    void saveAttachment(long id, byte[] pdf) {
        jdbc.sql("""
                INSERT INTO application_attachments (application_id, pdf) VALUES (:id, :pdf)
                ON CONFLICT (application_id) DO UPDATE SET pdf = excluded.pdf
                """).param("id", id).param("pdf", pdf).update();
    }

    void deleteAttachment(long id) {
        jdbc.sql("DELETE FROM application_attachments WHERE application_id = :id").param("id", id).update();
    }

    Optional<byte[]> attachment(long id) {
        return jdbc.sql("SELECT pdf FROM application_attachments WHERE application_id = :id")
                .param("id", id).query((row, index) -> row.getBytes("pdf")).optional();
    }

    void lockApplication(String email) {
        jdbc.sql("SELECT id FROM student_applications WHERE student_email = :email FOR UPDATE")
                .param("email", email).query(Long.class).optional();
    }

    void restart(long id) {
        jdbc.sql("DELETE FROM student_applications WHERE id = :id").param("id", id).update();
    }

    record Application(long id, long regionId, String region, String personalLetter, boolean submitted,
                       boolean hasAttachment, boolean locked) {}
    record Placement(long placeId, String name, String municipality) {}
}
