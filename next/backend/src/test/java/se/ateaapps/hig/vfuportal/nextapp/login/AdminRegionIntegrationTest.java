package se.ateaapps.hig.vfuportal.nextapp.login;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@SpringBootTest(properties = "vfu.dev.accounts=true")
@EnabledIfEnvironmentVariable(named = "VFU_ADMIN_INTEGRATION_TEST", matches = "true")
class AdminRegionIntegrationTest {
    private static final String SCHEMA = "admin_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final String API = "/api/admin/regions";

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.flyway.default-schema", () -> SCHEMA);
        properties.add("spring.datasource.hikari.connection-init-sql", () -> "SET search_path TO " + SCHEMA);
    }

    @AfterAll
    static void removeIsolatedSchema(@Autowired JdbcClient jdbc) {
        jdbc.sql("DROP SCHEMA " + SCHEMA + " CASCADE").update();
    }

    @Test
    void managesRegionsAndSharedMunicipalitiesWithAdminOnly() throws Exception {
        var admin = session(PortalRole.ADMIN);
        var student = session(PortalRole.STUDENT);
        mvc.perform(get(API)).andExpect(status().isUnauthorized());
        mvc.perform(get(API).session(student)).andExpect(status().isForbidden());
        mvc.perform(post(API).session(admin).header("Origin", "https://other.example.test")
                .contentType(APPLICATION_JSON).content("{\"name\":\"Otillåten\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post(API).session(admin).contentType(APPLICATION_JSON).content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest());

        createRegion(admin, "  AdmintestortA  ");
        createRegion(admin, "AdmintestortB");
        long first = region("AdmintestortA");
        long second = region("AdmintestortB");
        mvc.perform(get(API).session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("AdmintestortA")));
        mvc.perform(post(API).session(admin).contentType(APPLICATION_JSON)
                .content("{\"name\":\"AdmintestortA\"}"))
                .andExpect(status().isConflict());

        addMunicipality(admin, first, "Admintestkommun");
        addMunicipality(admin, second, "Admintestkommun");
        long municipality = municipality("Admintestkommun");
        mvc.perform(post(API + "/" + first + "/municipalities").session(admin)
                .contentType(APPLICATION_JSON).content("{\"name\":\"Admintestkommun\"}"))
                .andExpect(status().isConflict());
        mvc.perform(delete(API + "/" + first).session(student)).andExpect(status().isForbidden());
        mvc.perform(delete(API + "/" + first).session(admin)).andExpect(status().isNoContent());
        assertEquals(1, jdbc.sql("SELECT count(*) FROM municipalities WHERE id = :id")
                .param("id", municipality).query(Integer.class).single());
        mvc.perform(delete(API + "/" + second + "/municipalities/" + municipality).session(admin))
                .andExpect(status().isNoContent());
        assertEquals(0, jdbc.sql("SELECT count(*) FROM municipalities WHERE id = :id")
                .param("id", municipality).query(Integer.class).single());
        mvc.perform(delete(API + "/" + second).session(admin)).andExpect(status().isNoContent());
    }

    @Test
    void keepsRegionsAndMunicipalitiesUsedByApplicationsOrUnits() throws Exception {
        var admin = session(PortalRole.ADMIN);
        createRegion(admin, "Adminupptagenort");
        long region = region("Adminupptagenort");
        addMunicipality(admin, region, "Adminupptagenkommun");
        long municipality = municipality("Adminupptagenkommun");

        jdbc.sql("INSERT INTO units (name, municipality_id) VALUES ('Testverksamhet', :id)")
                .param("id", municipality).update();
        mvc.perform(delete(API + "/" + region + "/municipalities/" + municipality).session(admin))
                .andExpect(status().isConflict());
        mvc.perform(delete(API + "/" + region).session(admin)).andExpect(status().isConflict());
        jdbc.sql("DELETE FROM units WHERE municipality_id = :id").param("id", municipality).update();

        jdbc.sql("""
                INSERT INTO student_applications (student_email, region_id, personal_letter)
                VALUES ('student@example.test', :region, 'Testbrev')
                """).param("region", region).update();
        mvc.perform(delete(API + "/" + region).session(admin)).andExpect(status().isConflict());
        jdbc.sql("DELETE FROM student_applications WHERE region_id = :region").param("region", region).update();
        mvc.perform(delete(API + "/" + region).session(admin)).andExpect(status().isNoContent());
    }

    private void createRegion(MockHttpSession admin, String name) throws Exception {
        mvc.perform(post(API).session(admin).contentType(APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isNoContent());
    }

    private void addMunicipality(MockHttpSession admin, long region, String name) throws Exception {
        mvc.perform(post(API + "/" + region + "/municipalities").session(admin)
                .contentType(APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isNoContent());
    }

    private long region(String name) {
        return jdbc.sql("SELECT id FROM study_regions WHERE name = :name").param("name", name)
                .query(Long.class).single();
    }

    private long municipality(String name) {
        return jdbc.sql("SELECT id FROM municipalities WHERE name = :name").param("name", name)
                .query(Long.class).single();
    }

    private static MockHttpSession session(PortalRole role) {
        var session = new MockHttpSession();
        session.setAttribute(PortalSession.class.getName(), new PortalSession("test@example.test", role));
        return session;
    }
}
