package se.ateaapps.hig.vfuportal.nextapp.login;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginFlowTest {
    private static final String EMAIL = "person@example.test";
    private static final String HASH = "1000:000102030405060708090a0b0c0d0e0f1011121314151617:"
            + "f93398793ae001e2daf4b6b7b6c9c8c8d97e53592a54a0b0";

    private PortalAccounts accounts;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        accounts = mock(PortalAccounts.class);
        mvc = MockMvcBuilders.standaloneSetup(
                new LoginController(new PortalAuthentication(accounts)), new RoleHomeController()).build();
    }

    @ParameterizedTest
    @EnumSource(PortalRole.class)
    void sessionGrantsOnlyTheAuthenticatedRoleAndEndsOnLogout(PortalRole role) throws Exception {
        when(accounts.passwordHashesFor(EMAIL)).thenReturn(Map.of(role, HASH));
        MockHttpSession session = new MockHttpSession();
        String oldSessionId = session.getId();
        mvc.perform(login("Test-åäö & 431").session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.redirectUrl").value(role.home()));
        assertNotEquals(oldSessionId, session.getId());

        for (PortalRole candidate : PortalRole.values()) {
            String route = "/api/portal" + candidate.home().substring(0, candidate.home().length() - 1);
            mvc.perform(get(route)).andExpect(status().isUnauthorized());
            mvc.perform(get(route).session(session))
                    .andExpect(candidate == role ? status().isOk() : status().isForbidden());
        }

        mvc.perform(post("/api/logout").session(session).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$.redirectUrl").value("/login/"));
        assertTrue(session.isInvalid());
    }

    @Test
    void selectsTheFirstMatchingRoleInReferenceOrder() throws Exception {
        when(accounts.passwordHashesFor(EMAIL)).thenReturn(Map.of(
                PortalRole.ADMIN, "", PortalRole.HANDLEDARE, HASH,
                PortalRole.VFU_SAMORDNARE, HASH, PortalRole.STUDENT, HASH));
        mvc.perform(login("Test-åäö & 431"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.redirectUrl").value("/student/"));
    }

    @Test
    void rejectsWrongPasswordsAndCrossOriginLogin() throws Exception {
        when(accounts.passwordHashesFor(EMAIL)).thenReturn(Map.of(PortalRole.STUDENT, HASH));
        mvc.perform(login("wrong")).andExpect(status().isUnauthorized());
        mvc.perform(login("Test-åäö & 431").header("Origin", "https://different.example.test"))
                .andExpect(status().isForbidden());
    }

    private static MockHttpServletRequestBuilder login(String password) {
        return post("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"person@example.test","password":"%s"}
                        """.formatted(password));
    }
}
