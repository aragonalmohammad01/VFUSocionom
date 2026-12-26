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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@SpringBootTest(properties = "vfu.dev.accounts=true")
@EnabledIfEnvironmentVariable(named = "VFU_ADMIN_INTEGRATION_TEST", matches = "true")
class AdminStudentIntegrationTest {
    private static final String SCHEMA = "admin_student_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final String API = "/api/admin/students";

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
    void addsStudentWhoCanLogInAndRemovesApplicationWithPlacement() throws Exception {
        var admin = session(PortalRole.ADMIN);
        var student = session(PortalRole.STUDENT);
        String email = "ny-student@example.test";
        mvc.perform(get(API)).andExpect(status().isUnauthorized());
        mvc.perform(get(API).session(student)).andExpect(status().isForbidden());
        var result = mvc.perform(post(API).session(admin).contentType(APPLICATION_JSON).content("""
                {"email":"NY-STUDENT@example.test","fullName":"Ny Student","birthYear":2001}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email))
                .andReturn();
        String password = mapper.readTree(result.getResponse().getContentAsString()).get("temporaryPassword").asText();
        mvc.perform(post("/api/login").contentType(APPLICATION_JSON)
                .content(mapper.writeValueAsString(new LoginController.Credentials(email, password))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.redirectUrl").value("/student/"));
        mvc.perform(get(API + "/" + email).session(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ny Student"));

        long region = jdbc.sql("SELECT id FROM study_regions LIMIT 1").query(Long.class).single();
        long place = jdbc.sql("SELECT id FROM places LIMIT 1").query(Long.class).single();
        jdbc.sql("""
                INSERT INTO student_applications (student_email, region_id, personal_letter, submitted_at)
                VALUES (:email, :region, 'Testbrev', now())
                """).param("email", email).param("region", region).update();
        jdbc.sql("""
                INSERT INTO student_placements (application_id, place_id)
                SELECT id, :place FROM student_applications WHERE student_email = :email
                """).param("place", place).param("email", email).update();
        mvc.perform(delete(API + "/" + email).session(admin)).andExpect(status().isNoContent());
        assertEquals(0, jdbc.sql("SELECT count(*) FROM portal_accounts WHERE email = :email AND role = 'STUDENT'")
                .param("email", email).query(Integer.class).single());
        assertEquals(0, jdbc.sql("SELECT count(*) FROM student_applications WHERE student_email = :email")
                .param("email", email).query(Integer.class).single());
    }

    @Test
    void previewsCsvAndImportsOnlyNewStudents() throws Exception {
        var admin = session(PortalRole.ADMIN);
        var file = new MockMultipartFile("file", "studenter.csv", "text/csv", (
                "Namn;E-post;Födelseår\nTeststudent;student@example.test;2001\nCSV Student;csv@example.test;2002\n")
                .getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart(API + "/csv/preview").file(file).session(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[1].email").value("csv@example.test"));
        mvc.perform(post(API + "/csv/import").session(admin).contentType(APPLICATION_JSON).content("""
                [{"email":"student@example.test","fullName":"Teststudent","birthYear":2001},
                 {"email":"csv@example.test","fullName":"CSV Student","birthYear":2002}]
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.existing").value(1))
                .andExpect(jsonPath("$.added.length()").value(1));
        mvc.perform(post(API + "/csv/import").session(admin).contentType(APPLICATION_JSON).content("""
                [{"email":"dubbel@example.test","fullName":"Första","birthYear":2001},
                 {"email":"dubbel@example.test","fullName":"Andra","birthYear":2002}]
                """)).andExpect(status().isBadRequest());
        assertEquals(0, jdbc.sql("SELECT count(*) FROM student_profiles WHERE email = 'dubbel@example.test'")
                .query(Integer.class).single());
    }

    private static MockHttpSession session(PortalRole role) {
        var session = new MockHttpSession();
        session.setAttribute(PortalSession.class.getName(), new PortalSession("admin@example.test", role));
        return session;
    }
}
