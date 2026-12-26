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
class AdminUnitIntegrationTest {
    private static final String SCHEMA = "admin_unit_test_" + UUID.randomUUID().toString().replace("-", "");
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
    void managesUnitsPlacesAndSupervisorRegistration() throws Exception {
        var admin = session(PortalRole.ADMIN);
        mvc.perform(get("/api/admin/units")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/units").session(session(PortalRole.STUDENT)))
                .andExpect(status().isForbidden());
        long region = jdbc.sql("SELECT id FROM study_regions WHERE name = 'Gävle (test)'")
                .query(Long.class).single();
        long municipality = jdbc.sql("SELECT id FROM municipalities WHERE name = 'Gävle kommun (test)'")
                .query(Long.class).single();
        var created = mvc.perform(post("/api/admin/units").session(admin).contentType(APPLICATION_JSON).content("""
                {"name":"Ny verksamhet","regionId":%d,"municipalityId":%d,"slots":2,"description":"Testinformation"}
                """.formatted(region, municipality))).andExpect(status().isOk()).andReturn();
        long unit = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        assertEquals(2, jdbc.sql("SELECT count(*) FROM places WHERE unit_id = :id")
                .param("id", unit).query(Integer.class).single());
        mvc.perform(put("/api/admin/units/" + unit).session(admin).contentType(APPLICATION_JSON)
                .content("{\"name\":\"Ändrad verksamhet\",\"description\":\"Uppdaterad text\"}"))
                .andExpect(status().isNoContent());
        var newPlace = mvc.perform(post("/api/admin/units/" + unit + "/places").session(admin))
                .andExpect(status().isOk()).andReturn();
        long place = mapper.readTree(newPlace.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(put("/api/admin/places/" + place + "/reserved").session(admin)
                .contentType(APPLICATION_JSON).content("{\"reserved\":true}"))
                .andExpect(status().isNoContent());
        var invitation = mvc.perform(post("/api/admin/places/" + place + "/supervisors").session(admin)
                .contentType(APPLICATION_JSON).content("""
                {"email":"handledare@example.test","fullName":"Testhandledare","phoneNumber":"0701234567"}
                """)).andExpect(status().isOk()).andReturn();
        String link = mapper.readTree(invitation.getResponse().getContentAsString()).get("registrationLink").asText();
        String token = link.split("/activate/")[1].replace("/", "");
        mvc.perform(get("/api/activation/" + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Testhandledare"));
        mvc.perform(post("/api/activation/" + token).contentType(APPLICATION_JSON)
                .content("{\"password\":\"Säkert-testlösenord-123\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/login").contentType(APPLICATION_JSON).content("""
                {"email":"handledare@example.test","password":"Säkert-testlösenord-123"}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.redirectUrl").value("/handledare/"));
        mvc.perform(put("/api/admin/supervisors/handledare@example.test/phone").session(admin)
                .contentType(APPLICATION_JSON).content("{\"phoneNumber\":\"0709876543\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/admin/supervisors").session(admin)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("0709876543")));
        jdbc.sql("INSERT INTO portal_accounts (email, role) VALUES ('student-placement@example.test', 'STUDENT')").update();
        jdbc.sql("""
                INSERT INTO student_profiles (email, full_name, birth_year, phone_number)
                VALUES ('student-placement@example.test', 'Student på plats', 2000, '0701111111')
                """).update();
        long application = jdbc.sql("""
                INSERT INTO student_applications (student_email, region_id, personal_letter)
                VALUES ('student-placement@example.test', :region, 'Mitt brev') RETURNING id
                """).param("region", region).query(Long.class).single();
        jdbc.sql("INSERT INTO student_placements (application_id, place_id) VALUES (:application, :place)")
                .param("application", application).param("place", place).update();
        mvc.perform(get("/api/portal/handledare/places").session(session(PortalRole.STUDENT)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/portal/handledare/places")
                .session(session("handledare@example.test", PortalRole.HANDLEDARE)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].studentName").value("Student på plats"))
                .andExpect(jsonPath("$[0].studentPhone").value("0701111111"));
        jdbc.sql("DELETE FROM student_placements WHERE application_id = :application")
                .param("application", application).update();
        mvc.perform(delete("/api/admin/places/" + place + "/supervisors/handledare@example.test")
                .session(admin)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/places/" + place).session(admin)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/units/" + unit).session(admin)).andExpect(status().isNoContent());
    }

    private static MockHttpSession session(PortalRole role) {
        return session("admin@example.test", role);
    }

    private static MockHttpSession session(String email, PortalRole role) {
        var session = new MockHttpSession();
        session.setAttribute(PortalSession.class.getName(), new PortalSession(email, role));
        return session;
    }
}
