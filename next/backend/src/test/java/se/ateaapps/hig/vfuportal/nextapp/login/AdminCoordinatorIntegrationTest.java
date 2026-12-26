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

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@SpringBootTest(properties = "vfu.dev.accounts=true")
@EnabledIfEnvironmentVariable(named = "VFU_ADMIN_INTEGRATION_TEST", matches = "true")
class AdminCoordinatorIntegrationTest {
    private static final String SCHEMA = "admin_coordinator_test_" + UUID.randomUUID().toString().replace("-", "");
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
    void createsActivatesAndRemovesCoordinator() throws Exception {
        var admin = session(PortalRole.ADMIN);
        long region = jdbc.sql("SELECT id FROM study_regions WHERE name = 'Gävle (test)'")
                .query(Long.class).single();
        mvc.perform(get("/api/admin/coordinators").session(session(PortalRole.STUDENT)))
                .andExpect(status().isForbidden());
        var created = mvc.perform(post("/api/admin/coordinators").session(admin).contentType(APPLICATION_JSON)
                .content("""
                {"email":"samordnare@example.test","fullName":"Testsamordnare",
                 "phoneNumber":"0702222222","regionId":%d}
                """.formatted(region))).andExpect(status().isOk()).andReturn();
        String link = mapper.readTree(created.getResponse().getContentAsString()).get("registrationLink").asText();
        String token = link.split("/activate/")[1].replace("/", "");
        mvc.perform(get("/api/admin/coordinators").session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activated").value(false));
        mvc.perform(post("/api/activation/" + token).contentType(APPLICATION_JSON)
                .content("{\"password\":\"Säkert-testlösenord-123\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/login").contentType(APPLICATION_JSON).content("""
                {"email":"samordnare@example.test","password":"Säkert-testlösenord-123"}
                """)).andExpect(status().isOk())
                .andExpect(jsonPath("$.redirectUrl").value("/vfu-samordnare/"));
        mvc.perform(get("/api/admin/coordinators").session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].activated").value(true));
        mvc.perform(delete("/api/admin/coordinators/samordnare@example.test").session(admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/coordinators").session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").doesNotExist());
    }

    private static MockHttpSession session(PortalRole role) {
        var session = new MockHttpSession();
        session.setAttribute(PortalSession.class.getName(), new PortalSession("admin@example.test", role));
        return session;
    }
}
