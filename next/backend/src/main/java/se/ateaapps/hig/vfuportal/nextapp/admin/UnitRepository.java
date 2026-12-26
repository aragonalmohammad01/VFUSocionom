package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
class UnitRepository {
    private final JdbcClient jdbc;

    UnitRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<UnitService.Unit> all() {
        Map<Long, UnitService.Unit> units = new LinkedHashMap<>();
        jdbc.sql("""
                SELECT u.id, u.name, u.description, u.municipality_id, m.name AS municipality,
                       COALESCE(string_agg(DISTINCT r.name, ', ' ORDER BY r.name), '') AS regions
                FROM units u JOIN municipalities m ON m.id = u.municipality_id
                LEFT JOIN region_municipalities rm ON rm.municipality_id = m.id
                LEFT JOIN study_regions r ON r.id = rm.region_id
                GROUP BY u.id, m.name ORDER BY u.name, u.id
                """).query((rs, row) -> {
            long id = rs.getLong("id");
            units.put(id, new UnitService.Unit(id, rs.getString("name"), rs.getString("description"),
                    rs.getLong("municipality_id"), rs.getString("municipality"), rs.getString("regions"),
                    new ArrayList<>()));
            return id;
        }).list();
        Map<Long, UnitService.Place> places = new LinkedHashMap<>();
        jdbc.sql("""
                SELECT p.id, p.unit_id, p.reserved, a.student_email, sp.full_name AS student_name
                FROM places p
                LEFT JOIN student_placements pl ON pl.place_id = p.id
                LEFT JOIN student_applications a ON a.id = pl.application_id
                LEFT JOIN student_profiles sp ON sp.email = a.student_email
                ORDER BY p.id
                """).query((rs, row) -> {
            long id = rs.getLong("id");
            var place = new UnitService.Place(id, rs.getBoolean("reserved"),
                    rs.getString("student_email"), rs.getString("student_name"), new ArrayList<>());
            places.put(id, place);
            var unit = units.get(rs.getLong("unit_id"));
            if (unit != null) unit.places().add(place);
            return id;
        }).list();
        jdbc.sql("""
                SELECT ps.place_id, ps.email, ps.full_name,
                       COALESCE(s.phone_number, '') AS phone_number,
                       a.password_hash IS NOT NULL AS activated
                FROM place_supervisors ps
                LEFT JOIN supervisor_profiles s ON s.email = ps.email
                LEFT JOIN portal_accounts a ON a.email = ps.email AND a.role = 'HANDLEDARE'
                ORDER BY ps.full_name, ps.email
                """).query((rs, row) -> {
            var place = places.get(rs.getLong("place_id"));
            if (place != null) place.supervisors().add(new UnitService.Supervisor(
                    rs.getString("email"), rs.getString("full_name"), rs.getString("phone_number"),
                    rs.getBoolean("activated")));
            return 0;
        }).list();
        return List.copyOf(units.values());
    }

    Optional<UnitService.UnitInfo> unit(long id) {
        return jdbc.sql("SELECT id, name, description, municipality_id FROM units WHERE id = :id FOR UPDATE")
                .param("id", id).query(UnitService.UnitInfo.class).optional();
    }

    Optional<UnitService.PlaceInfo> place(long id) {
        return jdbc.sql("SELECT id, unit_id, reserved FROM places WHERE id = :id FOR UPDATE")
                .param("id", id).query(UnitService.PlaceInfo.class).optional();
    }

    boolean municipalityInRegion(long municipalityId, long regionId) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM region_municipalities
                WHERE municipality_id = :municipality AND region_id = :region)
                """).param("municipality", municipalityId).param("region", regionId)
                .query(Boolean.class).single();
    }

    long addUnit(String name, long municipalityId, String description, int slots) {
        long id = jdbc.sql("""
                INSERT INTO units (name, municipality_id, description)
                VALUES (:name, :municipality, :description) RETURNING id
                """).param("name", name).param("municipality", municipalityId)
                .param("description", description).query(Long.class).single();
        jdbc.sql("INSERT INTO places (unit_id) SELECT :id FROM generate_series(1, :slots)")
                .param("id", id).param("slots", slots).update();
        return id;
    }

    void updateUnit(long id, String name, String description) {
        jdbc.sql("UPDATE units SET name = :name, description = :description WHERE id = :id")
                .param("id", id).param("name", name).param("description", description).update();
    }

    boolean unitHasStudentData(long id) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM student_preferences WHERE unit_id = :id)
                    OR EXISTS (SELECT 1 FROM student_placements sp JOIN places p ON p.id = sp.place_id
                               WHERE p.unit_id = :id)
                """).param("id", id).query(Boolean.class).single();
    }

    boolean placeHasStudent(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM student_placements WHERE place_id = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    boolean unitHasSupervisors(long id) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM place_supervisors ps JOIN places p ON p.id = ps.place_id
                               WHERE p.unit_id = :id)
                """).param("id", id).query(Boolean.class).single();
    }

    boolean placeHasSupervisor(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM place_supervisors WHERE place_id = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    void deleteUnit(long id) {
        var supervisors = supervisorEmailsForUnit(id);
        jdbc.sql("DELETE FROM place_supervisors WHERE place_id IN (SELECT id FROM places WHERE unit_id = :id)")
                .param("id", id).update();
        jdbc.sql("DELETE FROM places WHERE unit_id = :id").param("id", id).update();
        jdbc.sql("DELETE FROM units WHERE id = :id").param("id", id).update();
        supervisors.forEach(this::deleteSupervisorIfUnlinked);
    }

    long addPlace(long unitId) {
        return jdbc.sql("INSERT INTO places (unit_id) VALUES (:id) RETURNING id")
                .param("id", unitId).query(Long.class).single();
    }

    void deletePlace(long id) {
        var supervisors = jdbc.sql("SELECT email FROM place_supervisors WHERE place_id = :id")
                .param("id", id).query(String.class).list();
        jdbc.sql("DELETE FROM place_supervisors WHERE place_id = :id").param("id", id).update();
        jdbc.sql("DELETE FROM places WHERE id = :id").param("id", id).update();
        supervisors.forEach(this::deleteSupervisorIfUnlinked);
    }

    void setReserved(long id, boolean reserved) {
        jdbc.sql("UPDATE places SET reserved = :reserved WHERE id = :id")
                .param("id", id).param("reserved", reserved).update();
    }

    Optional<UnitService.Supervisor> supervisor(String email) {
        return jdbc.sql("""
                SELECT s.email, s.full_name, s.phone_number,
                       a.password_hash IS NOT NULL AS activated
                FROM supervisor_profiles s
                JOIN portal_accounts a ON a.email = s.email AND a.role = 'HANDLEDARE'
                WHERE s.email = :email
                """).param("email", email).query(UnitService.Supervisor.class).optional();
    }

    boolean supervisorAccountExists(String email) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM portal_accounts WHERE email = :email AND role = 'HANDLEDARE')")
                .param("email", email).query(Boolean.class).single();
    }

    void addSupervisor(String email, String name, String phone, long placeId) {
        jdbc.sql("""
                INSERT INTO portal_accounts (email, role) VALUES (:email, 'HANDLEDARE')
                ON CONFLICT DO NOTHING
                """).param("email", email).update();
        jdbc.sql("""
                INSERT INTO supervisor_profiles (email, full_name, phone_number)
                VALUES (:email, :name, :phone) ON CONFLICT DO NOTHING
                """).param("email", email).param("name", name).param("phone", phone).update();
        jdbc.sql("""
                INSERT INTO place_supervisors (place_id, email, full_name)
                VALUES (:place, :email, :name)
                """).param("place", placeId).param("email", email).param("name", name).update();
    }

    void updateSupervisorPhone(String email, String phone) {
        jdbc.sql("UPDATE supervisor_profiles SET phone_number = :phone WHERE email = :email")
                .param("email", email).param("phone", phone).update();
    }

    boolean supervisorOnPlace(String email, long placeId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM place_supervisors WHERE email = :email AND place_id = :place)")
                .param("email", email).param("place", placeId).query(Boolean.class).single();
    }

    void removeSupervisor(long placeId, String email) {
        jdbc.sql("DELETE FROM place_supervisors WHERE place_id = :place AND email = :email")
                .param("place", placeId).param("email", email).update();
        deleteSupervisorIfUnlinked(email);
    }

    private List<String> supervisorEmailsForUnit(long id) {
        return jdbc.sql("""
                SELECT DISTINCT email FROM place_supervisors WHERE place_id IN
                (SELECT id FROM places WHERE unit_id = :id)
                """).param("id", id).query(String.class).list();
    }

    private void deleteSupervisorIfUnlinked(String email) {
        if (!jdbc.sql("SELECT EXISTS (SELECT 1 FROM place_supervisors WHERE email = :email)")
                .param("email", email).query(Boolean.class).single()) {
            jdbc.sql("DELETE FROM portal_accounts WHERE email = :email AND role = 'HANDLEDARE'")
                    .param("email", email).update();
        }
    }

    int deleteAllSupervisors() {
        jdbc.sql("DELETE FROM place_supervisors").update();
        return jdbc.sql("DELETE FROM portal_accounts WHERE role = 'HANDLEDARE'").update();
    }

    List<UnitService.Supervisor> supervisors() {
        return jdbc.sql("""
                SELECT s.email, s.full_name, s.phone_number,
                       a.password_hash IS NOT NULL AS activated
                FROM supervisor_profiles s
                JOIN portal_accounts a ON a.email = s.email AND a.role = 'HANDLEDARE'
                ORDER BY s.full_name, s.email
                """).query(UnitService.Supervisor.class).list();
    }
}
