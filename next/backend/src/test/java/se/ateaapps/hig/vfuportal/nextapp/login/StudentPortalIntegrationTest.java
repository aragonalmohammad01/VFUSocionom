package se.ateaapps.hig.vfuportal.nextapp.login;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@SpringBootTest(properties = "vfu.dev.accounts=true")
@EnabledIfEnvironmentVariable(named = "VFU_STUDENT_INTEGRATION_TEST", matches = "true")
class StudentPortalIntegrationTest {
    private static final String SCHEMA = "student_test_" + UUID.randomUUID().toString().replace("-", "");
    private static final String STUDENT = "student@example.test";
    private static final String OTHER = "other@example.test";
    private static final String ADMIN = "admin@example.test";
    private static final String API = "/api/student";

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper jsonMapper;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        properties.add("spring.flyway.default-schema", () -> SCHEMA);
        properties.add("spring.datasource.hikari.connection-init-sql", () -> "SET search_path TO " + SCHEMA);
    }

    @AfterAll
    static void removeIsolatedSchema(@Autowired JdbcClient jdbc) {
        jdbc.sql("DROP SCHEMA " + SCHEMA + " CASCADE").update();
    }

    @BeforeEach
    void reset() {
        jdbc.sql("DELETE FROM student_placements").update();
        jdbc.sql("DELETE FROM student_applications").update();
        jdbc.sql("UPDATE application_settings SET max_preferences = 10").update();
        jdbc.sql("INSERT INTO portal_accounts (email, role) VALUES (:email, 'STUDENT') ON CONFLICT DO NOTHING")
                .param("email", OTHER).update();
        jdbc.sql("""
                INSERT INTO student_profiles (email, full_name, birth_year)
                VALUES (:email, 'Annan teststudent', 2002) ON CONFLICT DO NOTHING
                """).param("email", OTHER).update();
    }

    @Test
    void registersRanksAndRestartsWithoutLosingAccountOrPhone() throws Exception {
        MockHttpSession student = session(STUDENT, PortalRole.STUDENT);
        MockHttpSession admin = session(ADMIN, PortalRole.ADMIN);
        long region = region("Gävle (test)");
        mvc.perform(get(API + "/application").session(student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("NEW"))
                .andExpect(jsonPath("$.profile.fullName").value("Teststudent"));
        mvc.perform(registerRequest(student, -1)).andExpect(status().isBadRequest());
        mvc.perform(registerRequest(student, region).file(file("Syntetisk text"))).andExpect(status().isBadRequest());
        mvc.perform(registerRequest(student, region).file(file("%PDF-1.7\n%%EOF\n"))).andExpect(status().isNoContent());
        mvc.perform(registerRequest(student, region)).andExpect(status().isConflict());
        mvc.perform(get(API + "/attachment").session(student))
                .andExpect(status().isOk()).andExpect(header().string("Content-Disposition", containsString("attachment")));
        mvc.perform(get(API + "/attachment").session(session(OTHER, PortalRole.STUDENT))).andExpect(status().isNotFound());
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.state").value("CHOOSE_VFU")).andExpect(jsonPath("$.requiredPreferences").value(10));

        mvc.perform(put("/api/admin/student-settings").session(student).contentType(APPLICATION_JSON)
                .content("{\"maxPreferences\":2}")).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/student-settings").session(admin).contentType(APPLICATION_JSON)
                .content("{\"maxPreferences\":2}")).andExpect(status().isNoContent());
        var choices = jdbc.sql("SELECT id FROM units ORDER BY name LIMIT 2").query(Long.class).list();
        choose(student, choices.get(0), choices.get(0), 400);
        choose(student, choices.get(0), -1, 400);
        choose(student, choices.get(1), choices.get(0), 204);
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.state").value("STATUS"))
                .andExpect(jsonPath("$.preferences[0].name").value("Testverksamhet 02"))
                .andExpect(jsonPath("$.application.hasAttachment").value(true));
        mvc.perform(multipart(HttpMethod.PUT, API + "/letter")
                .file(json("letter", "{\"personalLetter\":\"Uppdaterad testtext\",\"removeAttachment\":true}"))
                .session(student)).andExpect(status().isNoContent());
        mvc.perform(get(API + "/attachment").session(student)).andExpect(status().isNotFound());
        mvc.perform(delete(API + "/application").session(student)).andExpect(status().isNoContent());
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.state").value("NEW")).andExpect(jsonPath("$.profile.phoneNumber").value("0700000000"));
    }

    @Test
    void protectsSessionAndKeepsDraftPlacementPrivate() throws Exception {
        MockHttpSession student = session(STUDENT, PortalRole.STUDENT);
        mvc.perform(get(API + "/application")).andExpect(status().isUnauthorized());
        mvc.perform(get(API + "/application").session(session(ADMIN, PortalRole.ADMIN))).andExpect(status().isForbidden());
        mvc.perform(registerRequest(student, region("Gävle (test)")).header("Origin", "https://other.example.test"))
                .andExpect(status().isForbidden());
        mvc.perform(registerRequest(student, region("Bollnäs (test)"))).andExpect(status().isNoContent());
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.requiredPreferences").value(0))
                .andExpect(jsonPath("$.editable").value(true));
        choose(student, 1, 2, 409);
        mvc.perform(delete(API + "/application").session(student)).andExpect(status().isNoContent());
        mvc.perform(get(API + "/application").session(student)).andExpect(jsonPath("$.state").value("NEW"));
        mvc.perform(registerRequest(student, region("Gävle (test)"))).andExpect(status().isNoContent());

        jdbc.sql("UPDATE student_applications SET submitted_at = now() WHERE student_email = :email")
                .param("email", STUDENT).update();
        jdbc.sql("""
                INSERT INTO student_placements (application_id, place_id)
                SELECT id, (SELECT min(id) FROM places) FROM student_applications WHERE student_email = :email
                """).param("email", STUDENT).update();
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.assignment").doesNotExist()).andExpect(jsonPath("$.editable").value(false));
        mvc.perform(delete(API + "/application").session(student)).andExpect(status().isConflict());
        mvc.perform(multipart(HttpMethod.PUT, API + "/letter")
                .file(json("letter", "{\"personalLetter\":\"Låst testbrev\"}")).session(student))
                .andExpect(status().isConflict());
        jdbc.sql("UPDATE student_placements SET published_at = now()").update();
        jdbc.sql("""
                INSERT INTO place_supervisors (place_id, email, full_name)
                SELECT place_id, 'supervisor@example.test', 'Testhandledare' FROM student_placements
                ON CONFLICT DO NOTHING
                """).update();
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.assignment.supervisors[0].email").value("supervisor@example.test"));
        mvc.perform(get(API + "/application").param("email", STUDENT).session(session(OTHER, PortalRole.STUDENT)))
                .andExpect(jsonPath("$.profile.email").value(OTHER)).andExpect(jsonPath("$.state").value("NEW"));
    }

    @Test
    void acceptsTenDistinctChoicesAndUsesAvailableCountWhenItIsSmaller() throws Exception {
        MockHttpSession student = session(STUDENT, PortalRole.STUDENT);
        MockHttpSession other = session(OTHER, PortalRole.STUDENT);
        long region = region("Gävle (test)");
        mvc.perform(registerRequest(student, region)).andExpect(status().isNoContent());
        var choices = jdbc.sql("SELECT id FROM units ORDER BY name").query(Long.class).list();
        mvc.perform(post(API + "/preferences").session(student).contentType(APPLICATION_JSON)
                .content("{\"unitIds\":" + choices + "}")).andExpect(status().isBadRequest());
        mvc.perform(post(API + "/preferences").session(student).contentType(APPLICATION_JSON)
                .content("{\"unitIds\":" + choices.subList(0, 10) + "}")).andExpect(status().isNoContent());

        jdbc.sql("UPDATE application_settings SET max_preferences = 20").update();
        mvc.perform(registerRequest(other, region)).andExpect(status().isNoContent());
        mvc.perform(get(API + "/application").session(other))
                .andExpect(jsonPath("$.requiredPreferences").value(11));
        mvc.perform(post(API + "/preferences").session(other).contentType(APPLICATION_JSON)
                .content("{\"unitIds\":" + choices + "}")).andExpect(status().isNoContent());
        mvc.perform(get(API + "/application").session(student)).andExpect(jsonPath("$.preferences.length()").value(10));
        mvc.perform(get(API + "/application").session(other)).andExpect(jsonPath("$.preferences.length()").value(11));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0701234567", "+46701234567", "+46 70-123 45 67"})
    void storesValidPhonesAsText(String phone) throws Exception {
        var student = session(STUDENT, PortalRole.STUDENT);
        mvc.perform(registration(student, region("Gävle (test)"), " " + phone + " ", "Testbrev", true))
                .andExpect(status().isNoContent());
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.profile.phoneNumber").value(phone));
    }

    @ParameterizedTest
    @ValueSource(strings = {"070abc4567", "070/1234567", "++46701234567", "070\n1234567", "0701234567\n"})
    void rejectsInvalidPhonesThroughApiAndDatabase(String phone) throws Exception {
        var student = session(STUDENT, PortalRole.STUDENT);
        mvc.perform(registration(student, region("Gävle (test)"), phone, "Testbrev", true))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString("telefonnummer")));
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.state").value("NEW"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.sql("""
                UPDATE student_profiles SET phone_number = :phone WHERE email = :email
                """).param("phone", phone).param("email", STUDENT).update());
    }

    @Test
    void rejectsMissingFieldsAndFractionalIdsWithUsefulErrors() throws Exception {
        var student = session(STUDENT, PortalRole.STUDENT);
        long region = region("Gävle (test)");
        mvc.perform(registration(student, region, "", "Testbrev", false))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString("Bekräfta")));
        mvc.perform(registration(student, region, "", " ", true))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString("personligt brev")));
        mvc.perform(multipart(API + "/register").session(student))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString("format")));
        mvc.perform(registerRequest(student, region)).andExpect(status().isNoContent());
        mvc.perform(post(API + "/preferences").session(student).contentType(APPLICATION_JSON)
                .content("{\"unitIds\":[1.9]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString("format")));
        mvc.perform(post(API + "/preferences").session(student).contentType(APPLICATION_JSON)
                .content("{\"unitIds\":[null]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail", containsString("giltig verksamhet")));
        mvc.perform(delete(API + "/application").session(session(OTHER, PortalRole.STUDENT)).param("email", STUDENT))
                .andExpect(status().isConflict());
        mvc.perform(get(API + "/application").session(student))
                .andExpect(jsonPath("$.state").value("CHOOSE_VFU"));
    }

    private MockMultipartHttpServletRequestBuilder registration(MockHttpSession student, long region, String phone,
                                                                 String letter, boolean accepted) throws Exception {
        var request = multipart(API + "/register").file(json("registration", jsonMapper.writeValueAsString(Map.of(
                "regionId", region, "phoneNumber", phone, "personalLetter", letter, "acceptedDataProcessing", accepted))));
        request.session(student);
        return request;
    }

    private long region(String name) {
        return jdbc.sql("SELECT id FROM study_regions WHERE name = :name").param("name", name).query(Long.class).single();
    }

    private void choose(MockHttpSession student, long first, long second, int expectedStatus) throws Exception {
        mvc.perform(post(API + "/preferences").session(student).contentType(APPLICATION_JSON)
                .content("{\"unitIds\":[%d,%d]}".formatted(first, second))).andExpect(status().is(expectedStatus));
    }

    private static MockMultipartHttpServletRequestBuilder registerRequest(
            MockHttpSession student, long region) {
        var request = multipart(API + "/register").file(json("registration", """
                {"regionId":%d,"phoneNumber":"0700000000","personalLetter":"Ett syntetiskt brev","acceptedDataProcessing":true}
                """.formatted(region)));
        request.session(student);
        return request;
    }

    private static MockHttpSession session(String email, PortalRole role) {
        var session = new MockHttpSession();
        session.setAttribute(PortalSession.class.getName(), new PortalSession(email, role));
        return session;
    }

    private static MockMultipartFile json(String name, String content) {
        return new MockMultipartFile(name, "", "application/json", content.getBytes(StandardCharsets.UTF_8));
    }

    private static MockMultipartFile file(String content) {
        return new MockMultipartFile("attachment", "test.pdf", "application/pdf", content.getBytes(StandardCharsets.UTF_8));
    }
}
