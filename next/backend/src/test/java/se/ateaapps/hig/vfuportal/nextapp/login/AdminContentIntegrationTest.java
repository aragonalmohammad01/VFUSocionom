package se.ateaapps.hig.vfuportal.nextapp.login;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@SpringBootTest(properties = "vfu.dev.accounts=true")
@EnabledIfEnvironmentVariable(named = "VFU_ADMIN_INTEGRATION_TEST", matches = "true")
class AdminContentIntegrationTest {
    private static final String SCHEMA = "admin_content_test_" + UUID.randomUUID().toString().replace("-", "");
    @Autowired MockMvc mvc;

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
    void editsSanitizedContentAndProtectsSupervisorFiles() throws Exception {
        var admin = session(PortalRole.ADMIN);
        var student = session(PortalRole.STUDENT);
        var supervisor = session(PortalRole.HANDLEDARE);
        mvc.perform(put("/api/admin/content/student_first").session(student).contentType(APPLICATION_JSON)
                .content("{\"body\":\"Otillåtet\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/content/student_first").session(admin).contentType(APPLICATION_JSON)
                .content("{\"body\":\"<h2>Välkommen</h2><script>alert(1)</script>\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/content/student_first").session(student)).andExpect(status().isOk())
                .andExpect(content().string(containsString("<h2>Välkommen</h2>")))
                .andExpect(content().string(not(containsString("<script>"))));
        mvc.perform(get("/api/content/student_first").session(supervisor))
                .andExpect(status().isForbidden());

        var file = new MockMultipartFile("file", "test.txt", "text/plain",
                "Testfil för handledare".getBytes(StandardCharsets.UTF_8));
        var uploaded = mvc.perform(multipart("/api/admin/supervisor-files").file(file).session(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.filename").value("test.txt"))
                .andReturn();
        long id = new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(uploaded.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/content/supervisor-files/" + id).session(student))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/content/supervisor-files/" + id).session(supervisor))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Testfil")));
        mvc.perform(delete("/api/admin/supervisor-files/" + id).session(admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/content/supervisor-files/" + id).session(supervisor))
                .andExpect(status().isNotFound());
    }

    private static MockHttpSession session(PortalRole role) {
        var session = new MockHttpSession();
        session.setAttribute(PortalSession.class.getName(), new PortalSession("test@example.test", role));
        return session;
    }
}
