package se.ateaapps.hig.vfuportal.nextapp.login;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LegacyLoginControllerTest {
    private HttpServer legacy;
    private String legacyOrigin;
    private MockMvc mvc;
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    @BeforeEach
    void startLegacyServer() throws IOException {
        legacy = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        legacyOrigin = "http://127.0.0.1:" + legacy.getAddress().getPort();
        legacy.start();
        mvc = MockMvcBuilders.standaloneSetup(new LegacyLoginController(URI.create(legacyOrigin))).build();
    }

    @AfterEach
    void stopLegacyServer() {
        legacy.stop(0);
    }

    @Test
    void returnsRoleDestinationAndSessionOnlyAfterSuccessfulLogin() throws Exception {
        legacy.createContext("/login/", exchange -> {
            try (exchange) {
                requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                exchange.getResponseHeaders().set("Location", "/student/");
                exchange.getResponseHeaders().set("Set-Cookie", "JSESSIONID=test-session; Path=/; HttpOnly");
                exchange.sendResponseHeaders(302, -1);
            }
        });

        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .header("Origin", "http://localhost")
                        .content("""
                                {"email":"student+test@example.test","password":"one&two"}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string("Set-Cookie", "JSESSIONID=test-session; Path=/; HttpOnly; SameSite=Lax"))
                .andExpect(jsonPath("$.redirectUrl").value(legacyOrigin + "/student/"));
        assertEquals("email=student%2Btest%40example.test&password=one%26two", requestBody.get());
    }

    @Test
    void returnsUnauthorizedWithoutPassingThroughLegacySessionOnInvalidLogin() throws Exception {
        legacy.createContext("/login/", exchange -> {
            try (exchange) {
                byte[] body = "<span>Felaktiga inloggningsuppgifter, sorry</span>".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Set-Cookie", "JSESSIONID=anonymous; Path=/; HttpOnly");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });

        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"student@example.test","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void rejectsBlankCredentialsBeforeContactingLegacyService() throws Exception {
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":" ","password":"password"}
                                """))
                .andExpect(status().isBadRequest());
        assertNull(requestBody.get());
    }

    @Test
    void rejectsLoginRequestsFromAnotherOrigin() throws Exception {
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .header("Origin", "http://localhost:9000")
                        .content("""
                                {"email":"student@example.test","password":"password"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void rejectsRedirectOutsideTheLegacyService() throws Exception {
        legacy.createContext("/login/", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Location", "https://example.test/admin/");
                exchange.getResponseHeaders().set("Set-Cookie", "JSESSIONID=test-session; Path=/; HttpOnly");
                exchange.sendResponseHeaders(302, -1);
            }
        });

        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@example.test","password":"password"}
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(header().doesNotExist("Set-Cookie"));
    }
}
