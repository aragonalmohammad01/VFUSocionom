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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@SpringBootTest(properties = "vfu.dev.accounts=true")
@EnabledIfEnvironmentVariable(named = "VFU_ADMIN_INTEGRATION_TEST", matches = "true")
class AdminCleanupIntegrationTest {
    private static final String SCHEMA = "admin_cleanup_test_" + UUID.randomUUID().toString().replace("-", "");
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
    void deletesOnlyUnusedUnitsAndRequiresAdminForBulkCleanup() throws Exception {
        var admin = session(PortalRole.ADMIN);
        long municipality = jdbc.sql("SELECT id FROM municipalities WHERE name = 'Gävle kommun (test)'")
                .query(Long.class).single();
        long unused = jdbc.sql("INSERT INTO units (name, municipality_id) VALUES ('Ledig', :id) RETURNING id")
                .param("id", municipality).query(Long.class).single();
        long selected = jdbc.sql("INSERT INTO units (name, municipality_id) VALUES ('Vald', :id) RETURNING id")
                .param("id", municipality).query(Long.class).single();
        long used = jdbc.sql("INSERT INTO units (name, municipality_id) VALUES ('Använd', :id) RETURNING id")
                .param("id", municipality).query(Long.class).single();
        jdbc.sql("INSERT INTO places (unit_id) VALUES (:id)").param("id", used).update();
        jdbc.sql("INSERT INTO place_supervisors (place_id, email, full_name) SELECT id, 'test@example.test', 'Handledare' FROM places WHERE unit_id = :id")
                .param("id", used).update();
        mvc.perform(get("/api/admin/cleanup/units").session(session(PortalRole.STUDENT)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/cleanup/units/delete").session(admin).contentType(APPLICATION_JSON)
                .content("[" + selected + "," + used + "]")).andExpect(status().isConflict());
        mvc.perform(get("/api/admin/cleanup/units").session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name=='Vald')]").exists())
                .andExpect(jsonPath("$[?(@.name=='Använd')]").doesNotExist());
        mvc.perform(post("/api/admin/cleanup/units/delete").session(admin).contentType(APPLICATION_JSON)
                .content("[" + selected + "]")).andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));
        int removable = jdbc.sql("SELECT count(*) FROM units WHERE id <> :used")
                .param("used", used).query(Integer.class).single();
        mvc.perform(delete("/api/admin/cleanup/units/unused").session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(removable));
        assertEquals(1, jdbc.sql("SELECT count(*) FROM units WHERE id = :used")
                .param("used", used).query(Integer.class).single());
        assertEquals(0, jdbc.sql("SELECT count(*) FROM units WHERE id = :unused")
                .param("unused", unused).query(Integer.class).single());
    }

    private static MockHttpSession session(PortalRole role) {
        var session = new MockHttpSession();
        session.setAttribute(PortalSession.class.getName(), new PortalSession("admin@example.test", role));
        return session;
    }
}
