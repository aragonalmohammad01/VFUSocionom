package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class CoordinatorRepository {
    private final JdbcClient jdbc;

    CoordinatorRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<CoordinatorService.Coordinator> all() {
        return jdbc.sql("""
                SELECT c.email, c.full_name, c.phone_number, c.region_id, r.name AS region,
                       a.password_hash IS NOT NULL AS activated
                FROM coordinator_profiles c
                JOIN study_regions r ON r.id = c.region_id
                JOIN portal_accounts a ON a.email = c.email AND a.role = 'VFU_SAMORDNARE'
                ORDER BY c.full_name, c.email
                """).query(CoordinatorService.Coordinator.class).list();
    }

    Optional<CoordinatorService.Coordinator> find(String email) {
        return jdbc.sql("""
                SELECT c.email, c.full_name, c.phone_number, c.region_id, r.name AS region,
                       a.password_hash IS NOT NULL AS activated
                FROM coordinator_profiles c
                JOIN study_regions r ON r.id = c.region_id
                JOIN portal_accounts a ON a.email = c.email AND a.role = 'VFU_SAMORDNARE'
                WHERE c.email = :email
                """).param("email", email).query(CoordinatorService.Coordinator.class).optional();
    }

    boolean regionExists(long id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM study_regions WHERE id = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    void add(String email, String name, String phone, long regionId) {
        jdbc.sql("INSERT INTO portal_accounts (email, role) VALUES (:email, 'VFU_SAMORDNARE')")
                .param("email", email).update();
        jdbc.sql("""
                INSERT INTO coordinator_profiles (email, full_name, phone_number, region_id)
                VALUES (:email, :name, :phone, :region)
                """).param("email", email).param("name", name).param("phone", phone)
                .param("region", regionId).update();
    }

    void delete(String email) {
        jdbc.sql("DELETE FROM portal_accounts WHERE email = :email AND role = 'VFU_SAMORDNARE'")
                .param("email", email).update();
    }
}
