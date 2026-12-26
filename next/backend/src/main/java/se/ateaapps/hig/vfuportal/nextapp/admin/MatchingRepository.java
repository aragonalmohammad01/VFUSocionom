package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
class MatchingRepository {
    private final JdbcClient jdbc;

    MatchingRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<MatchingService.Candidate> candidates() {
        return jdbc.sql("""
                SELECT a.student_email AS email, p.full_name, a.submitted_at,
                       a.region_id, r.name AS region
                FROM student_applications a JOIN student_profiles p ON p.email = a.student_email
                JOIN study_regions r ON r.id = a.region_id
                WHERE a.submitted_at IS NOT NULL
                  AND NOT EXISTS (SELECT 1 FROM student_placements sp WHERE sp.application_id = a.id)
                ORDER BY a.submitted_at, a.student_email
                """).query((rs, row) -> new MatchingService.Candidate(
                rs.getString("email"), rs.getString("full_name"),
                rs.getObject("submitted_at", OffsetDateTime.class),
                rs.getLong("region_id"), rs.getString("region"))).list();
    }

    List<MatchingService.Candidate> manualCandidates() {
        return jdbc.sql("""
                SELECT a.student_email AS email, p.full_name, a.submitted_at,
                       a.region_id, r.name AS region
                FROM student_applications a JOIN student_profiles p ON p.email = a.student_email
                JOIN study_regions r ON r.id = a.region_id
                WHERE NOT EXISTS (SELECT 1 FROM student_placements sp WHERE sp.application_id = a.id)
                ORDER BY p.full_name, a.student_email
                """).query((rs, row) -> new MatchingService.Candidate(
                rs.getString("email"), rs.getString("full_name"),
                rs.getObject("submitted_at", OffsetDateTime.class),
                rs.getLong("region_id"), rs.getString("region"))).list();
    }

    List<MatchingService.Preference> preferences() {
        return jdbc.sql("""
                SELECT a.student_email AS email, p.unit_id, p.priority
                FROM student_preferences p
                JOIN student_applications a ON a.id = p.application_id
                WHERE a.submitted_at IS NOT NULL
                  AND NOT EXISTS (SELECT 1 FROM student_placements sp WHERE sp.application_id = a.id)
                ORDER BY a.student_email, p.priority
                """).query(MatchingService.Preference.class).list();
    }

    List<MatchingService.OpenPlace> openPlaces() {
        return jdbc.sql("""
                SELECT p.id, p.unit_id, u.name AS unit_name, m.name AS municipality,
                       COALESCE(string_agg(DISTINCT r.name, ', ' ORDER BY r.name), '') AS regions,
                       COALESCE(string_agg(DISTINCT ps.full_name, ', ' ORDER BY ps.full_name), '') AS supervisors
                FROM places p JOIN units u ON u.id = p.unit_id
                JOIN municipalities m ON m.id = u.municipality_id
                LEFT JOIN region_municipalities rm ON rm.municipality_id = m.id
                LEFT JOIN study_regions r ON r.id = rm.region_id
                LEFT JOIN place_supervisors ps ON ps.place_id = p.id
                WHERE NOT p.reserved
                  AND NOT EXISTS (SELECT 1 FROM student_placements sp WHERE sp.place_id = p.id)
                GROUP BY p.id, u.id, m.id ORDER BY p.id
                """).query(MatchingService.OpenPlace.class).list();
    }

    List<MatchingService.Placement> placements() {
        return jdbc.sql("""
                SELECT a.student_email AS email, s.full_name, p.id AS place_id,
                       u.name AS unit_name, m.name AS municipality,
                       COALESCE((SELECT string_agg(ps.full_name, ', ' ORDER BY ps.full_name)
                                 FROM place_supervisors ps WHERE ps.place_id = p.id), '') AS supervisors,
                       sp.published_at IS NOT NULL AS published
                FROM student_placements sp
                JOIN student_applications a ON a.id = sp.application_id
                JOIN student_profiles s ON s.email = a.student_email
                JOIN places p ON p.id = sp.place_id JOIN units u ON u.id = p.unit_id
                JOIN municipalities m ON m.id = u.municipality_id
                ORDER BY s.full_name, a.student_email
                """).query(MatchingService.Placement.class).list();
    }

    MatchingService.Statistics statistics() {
        int students = jdbc.sql("SELECT count(*) FROM student_profiles").query(Integer.class).single();
        int registered = jdbc.sql("SELECT count(*) FROM student_applications").query(Integer.class).single();
        int placed = jdbc.sql("SELECT count(*) FROM student_placements").query(Integer.class).single();
        int places = jdbc.sql("SELECT count(*) FROM places").query(Integer.class).single();
        int emptyPlaces = jdbc.sql("""
                SELECT count(*) FROM places p WHERE NOT EXISTS
                (SELECT 1 FROM student_placements sp WHERE sp.place_id = p.id)
                """).query(Integer.class).single();
        var regions = jdbc.sql("""
                SELECT r.name AS region,
                       (SELECT count(*) FROM student_applications a WHERE a.region_id = r.id) AS students,
                       (SELECT count(*) FROM places p JOIN units u ON u.id = p.unit_id
                        JOIN region_municipalities rm ON rm.municipality_id = u.municipality_id
                        WHERE rm.region_id = r.id) AS places
                FROM study_regions r ORDER BY r.name
                """).query(MatchingService.RegionStatistics.class).list();
        return new MatchingService.Statistics(students, registered, placed, places, emptyPlaces, regions);
    }

    void assign(String email, long placeId) {
        jdbc.sql("""
                INSERT INTO student_placements (application_id, place_id)
                SELECT a.id, :place FROM student_applications a WHERE a.student_email = :email
                """).param("email", email).param("place", placeId).update();
    }

    boolean canManuallyAssign(String email, long placeId) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM student_applications a
                    JOIN places p ON p.id = :place AND NOT p.reserved
                    JOIN units u ON u.id = p.unit_id
                    JOIN region_municipalities rm ON rm.municipality_id = u.municipality_id
                                                 AND rm.region_id = a.region_id
                    WHERE a.student_email = :email
                    AND NOT EXISTS (SELECT 1 FROM student_placements sp WHERE sp.application_id = a.id)
                    AND NOT EXISTS (SELECT 1 FROM student_placements sp WHERE sp.place_id = p.id))
                """).param("email", email).param("place", placeId).query(Boolean.class).single();
    }

    boolean remove(String email) {
        return jdbc.sql("""
                DELETE FROM student_placements WHERE application_id IN
                (SELECT id FROM student_applications WHERE student_email = :email)
                """).param("email", email).update() > 0;
    }

    List<MatchingService.Notification> pendingNotifications() {
        return jdbc.sql("""
                SELECT a.student_email AS email, s.full_name, u.name AS unit_name,
                       sp.application_id
                FROM student_placements sp
                JOIN student_applications a ON a.id = sp.application_id
                JOIN student_profiles s ON s.email = a.student_email
                JOIN places p ON p.id = sp.place_id JOIN units u ON u.id = p.unit_id
                WHERE sp.published_at IS NULL
                ORDER BY a.student_email
                """).query(MatchingService.Notification.class).list();
    }

    void publish(long applicationId) {
        jdbc.sql("UPDATE student_placements SET published_at = now() WHERE application_id = :id")
                .param("id", applicationId).update();
    }
}
