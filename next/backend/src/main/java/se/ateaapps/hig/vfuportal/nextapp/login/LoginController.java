package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Optional;

@RestController
class LoginController {
    private final PortalAuthentication authentication;

    LoginController(PortalAuthentication authentication) {
        this.authentication = authentication;
    }

    @PostMapping(path = "/api/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Destination> login(@RequestBody Credentials credentials, HttpServletRequest request) {
        if (!sameOrigin(request)) return failure(HttpStatus.FORBIDDEN);
        if (credentials.email() == null || credentials.email().isBlank()
                || credentials.password() == null || credentials.password().isEmpty()) {
            return failure(HttpStatus.BAD_REQUEST);
        }

        Optional<PortalRole> role;
        try {
            role = authentication.authenticate(credentials.email(), credentials.password());
        } catch (DataAccessException e) {
            return failure(HttpStatus.SERVICE_UNAVAILABLE);
        }
        if (role.isEmpty()) return failure(HttpStatus.UNAUTHORIZED);

        new PortalSession(credentials.email(), role.get()).start(request);
        return destination(role.get().home());
    }

    @GetMapping("/api/session")
    ResponseEntity<Destination> session(HttpServletRequest request) {
        PortalSession session = PortalSession.current(request);
        return session == null ? failure(HttpStatus.UNAUTHORIZED) : destination(session.role().home());
    }

    @PostMapping(path = "/api/logout", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Destination> logout(HttpServletRequest request) {
        if (!sameOrigin(request)) return failure(HttpStatus.FORBIDDEN);
        boolean loggedIn = PortalSession.current(request) != null;
        PortalSession.end(request);
        return destination(loggedIn ? "/login/" : "/");
    }

    private static boolean sameOrigin(HttpServletRequest request) {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        URI url = URI.create(request.getRequestURL().toString());
        return origin == null || origin.equals(url.getScheme() + "://" + url.getRawAuthority());
    }

    private static ResponseEntity<Destination> destination(String path) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Destination(path));
    }

    private static ResponseEntity<Destination> failure(HttpStatus status) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).build();
    }

    record Credentials(String email, String password) {}
    record Destination(String redirectUrl) {}
}
