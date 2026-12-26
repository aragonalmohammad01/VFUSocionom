package se.ateaapps.hig.vfuportal.nextapp.login;

import com.fasterxml.jackson.databind.ObjectMapper;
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
class AdminMatchingIntegrationTest {
    private static final String SCHEMA = "admin_match_test_" + UUID.randomUUID().toString().replace("-", "");
    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper mapper;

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
    void previewsConfirmsPublishesAndRemovesPlacements() throws Exception {
        var admin = session(PortalRole.ADMIN);
        mvc.perform(get("/api/admin/matching")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/matching").session(session(PortalRole.STUDENT)))
                .andExpect(status().isForbidden());
        long region = jdbc.sql("SELECT id FROM study_regions WHERE name = 'Gävle (test)'")
                .query(Long.class).single();
        var units = jdbc.sql("SELECT id FROM units ORDER BY id LIMIT 2").query(Long.class).list();
        for (String email : new String[]{"student@example.test", "student-demo@example.test"}) {
            jdbc.sql("""
                    INSERT INTO student_applications (student_email, region_id, personal_letter, submitted_at)
                    VALUES (:email, :region, 'Testbrev', now())
                    """).param("email", email).param("region", region).update();
            jdbc.sql("""
                    INSERT INTO student_preferences (application_id, priority, unit_id)
                    SELECT id, 1, :unit FROM student_applications WHERE student_email = :email
                    """).param("unit", units.get(0)).param("email", email).update();
        }
        var overview = mvc.perform(get("/api/admin/matching").session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.matches.length()").value(1)).andReturn();
        var proposal = mapper.readTree(overview.getResponse().getContentAsString()).get("proposal").get("matches");
        var match = proposal.get(0);
        var selection = "[{\"email\":\"%s\",\"placeId\":%d}]".formatted(
                match.get("email").asText(), match.get("placeId").asLong());
        mvc.perform(post("/api/admin/matching/confirm").session(admin).contentType(APPLICATION_JSON)
                .content(selection)).andExpect(status().isNoContent());
        mvc.perform(post("/api/admin/matching/confirm").session(admin).contentType(APPLICATION_JSON)
                .content(selection)).andExpect(status().isConflict());
        assertEquals(1, jdbc.sql("SELECT count(*) FROM student_placements").query(Integer.class).single());
        mvc.perform(post("/api/admin/matching/notices").session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.simulated").value(1));
        assertEquals(1, jdbc.sql("SELECT count(*) FROM student_placements WHERE published_at IS NOT NULL")
                .query(Integer.class).single());
        mvc.perform(delete("/api/admin/matching/" + match.get("email").asText()).session(admin))
                .andExpect(status().isNoContent());
        assertEquals(0, jdbc.sql("SELECT count(*) FROM student_placements").query(Integer.class).single());
    }

    private static MockHttpSession session(PortalRole role) {
        var session = new MockHttpSession();
        session.setAttribute(PortalSession.class.getName(), new PortalSession("admin@example.test", role));
        return session;
    }
}
