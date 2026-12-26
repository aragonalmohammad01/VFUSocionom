package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

@Repository
class RegionRepository {
    private final JdbcClient jdbc;

    RegionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<RegionService.Region> regions() {
        var regions = new LinkedHashMap<Long, RegionService.Region>();
        jdbc.sql("""
                SELECT r.id AS region_id, r.name AS region_name,
                       m.id AS municipality_id, m.name AS municipality_name
                FROM study_regions r
                LEFT JOIN region_municipalities rm ON rm.region_id = r.id
                LEFT JOIN municipalities m ON m.id = rm.municipality_id
                ORDER BY r.name, m.name
                """).query((rs, row) -> {
            long id = rs.getLong("region_id");
            String name = rs.getString("region_name");
            var region = regions.computeIfAbsent(id, key ->
                    new RegionService.Region(key, name, new ArrayList<>()));
            if (rs.getObject("municipality_id") != null) {
                region.municipalities().add(new RegionService.Municipality(
                        rs.getLong("municipality_id"), rs.getString("municipality_name")));
            }
            return id;
        }).list();
        return List.copyOf(regions.values());
    }

    long addRegion(String name) {
        return jdbc.sql("INSERT INTO study_regions (name) VALUES (:name) RETURNING id")
                .param("name", name).query(Long.class).single();
    }

    Optional<Long> lockRegion(long id) {
        return jdbc.sql("SELECT id FROM study_regions WHERE id = :id FOR UPDATE")
                .param("id", id).query(Long.class).optional();
    }

    Optional<Long> municipalityId(String name) {
        return jdbc.sql("SELECT id FROM municipalities WHERE name = :name")
                .param("name", name).query(Long.class).optional();
    }

    long addMunicipality(String name) {
        return jdbc.sql("INSERT INTO municipalities (name) VALUES (:name) RETURNING id")
                .param("name", name).query(Long.class).single();
    }

    boolean linked(long regionId, long municipalityId) {
        return jdbc.sql("""
                SELECT EXISTS (SELECT 1 FROM region_municipalities
                               WHERE region_id = :region AND municipality_id = :municipality)
                """).param("region", regionId).param("municipality", municipalityId)
                .query(Boolean.class).single();
    }

    void link(long regionId, long municipalityId) {
        jdbc.sql("INSERT INTO region_municipalities (region_id, municipality_id) VALUES (:region, :municipality)")
                .param("region", regionId).param("municipality", municipalityId).update();
    }

    List<Long> municipalityIds(long regionId) {
        return jdbc.sql("SELECT municipality_id FROM region_municipalities WHERE region_id = :region")
                .param("region", regionId).query(Long.class).list();
    }

    boolean hasUnits(long municipalityId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM units WHERE municipality_id = :id)")
                .param("id", municipalityId).query(Boolean.class).single();
    }

    boolean hasApplications(long regionId) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM student_applications WHERE region_id = :id)")
                .param("id", regionId).query(Boolean.class).single();
    }

    void unlink(long regionId, long municipalityId) {
        jdbc.sql("DELETE FROM region_municipalities WHERE region_id = :region AND municipality_id = :municipality")
                .param("region", regionId).param("municipality", municipalityId).update();
    }

    void unlinkRegion(long regionId) {
        jdbc.sql("DELETE FROM region_municipalities WHERE region_id = :id").param("id", regionId).update();
    }

    void deleteRegion(long regionId) {
        jdbc.sql("DELETE FROM study_regions WHERE id = :id").param("id", regionId).update();
    }

    void deleteMunicipalityIfUnlinked(long municipalityId) {
        jdbc.sql("""
                DELETE FROM municipalities m WHERE m.id = :id
                AND NOT EXISTS (SELECT 1 FROM region_municipalities WHERE municipality_id = m.id)
                """).param("id", municipalityId).update();
    }
}
