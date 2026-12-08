package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;

@RestController
public class LegacyLoginController {
    private static final Set<String> ROLE_PAGES = Set.of("/admin/", "/student/", "/handledare/", "/vfu-samordnare/");
    private static final String SESSION_COOKIE = "JSESSIONID";

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    private final URI loginUrl;

    public LegacyLoginController(@Value("${vfu.legacy-url}") URI legacyUrl) {
        this.loginUrl = legacyUrl.resolve("/login/");
    }

    @PostMapping(path = "/api/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoginResult> login(@RequestBody Credentials credentials, HttpServletRequest request) {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        URI requestUrl = URI.create(request.getRequestURL().toString());
        String requestOrigin = requestUrl.getScheme() + "://" + requestUrl.getRawAuthority();
        if (origin != null && !origin.equals(requestOrigin)) {
            return failure(HttpStatus.FORBIDDEN);
        }
        if (credentials.email() == null || credentials.email().isBlank()
                || credentials.password() == null || credentials.password().isEmpty()) {
            return failure(HttpStatus.BAD_REQUEST);
        }

        String body = "email=" + encode(credentials.email().strip()) + "&password=" + encode(credentials.password());
        HttpRequest legacyRequest = HttpRequest.newBuilder(loginUrl)
                .timeout(Duration.ofSeconds(8))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            HttpResponse<String> reply = client.send(legacyRequest, HttpResponse.BodyHandlers.ofString());
            if (reply.statusCode() == 200 && reply.body().contains("Felaktiga inloggningsuppgifter")) {
                return failure(HttpStatus.UNAUTHORIZED);
            }
            if (reply.statusCode() != 302 && reply.statusCode() != 303) {
                return failure(HttpStatus.BAD_GATEWAY);
            }
            return successfulLogin(reply);
        } catch (IOException e) {
            return failure(HttpStatus.SERVICE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failure(HttpStatus.SERVICE_UNAVAILABLE);
        } catch (IllegalArgumentException e) {
            return failure(HttpStatus.BAD_GATEWAY);
        }
    }

    private ResponseEntity<LoginResult> successfulLogin(HttpResponse<String> reply) {
        URI destination = reply.headers().firstValue(HttpHeaders.LOCATION).map(loginUrl::resolve).orElse(null);
        if (destination == null || !loginUrl.resolve("/").equals(destination.resolve("/"))
                || !ROLE_PAGES.contains(destination.getPath())
                || destination.getRawQuery() != null || destination.getRawFragment() != null) {
            return failure(HttpStatus.BAD_GATEWAY);
        }

        return reply.headers().allValues(HttpHeaders.SET_COOKIE).stream()
                .filter(header -> header.startsWith(SESSION_COOKIE + "="))
                .flatMap(header -> HttpCookie.parse(header).stream())
                .filter(cookie -> !cookie.getValue().isBlank())
                .findFirst()
                .map(cookie -> ResponseEntity.ok()
                        .cacheControl(CacheControl.noStore())
                        .header(HttpHeaders.SET_COOKIE, ResponseCookie.from(SESSION_COOKIE, cookie.getValue())
                                .path("/").httpOnly(true).secure(cookie.getSecure() || "https".equals(loginUrl.getScheme()))
                                .sameSite("Lax").build().toString())
                        .body(new LoginResult(destination.toString())))
                .orElseGet(() -> failure(HttpStatus.BAD_GATEWAY));
    }

    private static ResponseEntity<LoginResult> failure(HttpStatus status) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).build();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public record Credentials(String email, String password) {}

    public record LoginResult(String redirectUrl) {}
}
