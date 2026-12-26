package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.login.LegacyPassword;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;

import static org.springframework.http.HttpStatus.*;

@Service
public class RegistrationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcClient jdbc;
    private final PortalMail mail;
    private final String publicUrl;

    RegistrationService(JdbcClient jdbc, PortalMail mail,
                        @Value("${vfu.public-url:}") String publicUrl,
                        @Value("${vfu.dev.accounts:false}") boolean development) {
        this.jdbc = jdbc;
        this.mail = mail;
        this.publicUrl = publicUrl.isBlank() && development ? "http://127.0.0.1:5173" : publicUrl.strip();
    }

    @Transactional
    public Invitation invite(String email, String name, String role) {
        if (publicUrl.isBlank()) throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                "VFU_PUBLIC_URL måste anges för registreringslänkar.");
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbc.sql("DELETE FROM registration_tokens WHERE email = :email AND role = :role")
                .param("email", email).param("role", role).update();
        jdbc.sql("""
                INSERT INTO registration_tokens (token_hash, email, role, expires_at)
                VALUES (:hash, :email, :role, now() + interval '7 days')
                """).param("hash", hash(token)).param("email", email).param("role", role).update();
        String link = publicUrl.replaceAll("/+$", "") + "/activate/" + token + "/";
        boolean sent = mail.invitation(name, email,
                role.equals("HANDLEDARE") ? "handledare" : "VFU-samordnare", link);
        return new Invitation(email, sent ? null : link, sent);
    }

    @Transactional(readOnly = true)
    public Pending pending(String token) {
        return jdbc.sql("""
                SELECT t.email, t.role, t.expires_at,
                       COALESCE(c.full_name, s.full_name) AS full_name
                FROM registration_tokens t
                LEFT JOIN coordinator_profiles c ON c.email = t.email AND t.role = 'VFU_SAMORDNARE'
                LEFT JOIN supervisor_profiles s ON s.email = t.email AND t.role = 'HANDLEDARE'
                WHERE t.token_hash = :hash AND t.expires_at > now()
                """).param("hash", hash(token)).query((rs, row) -> new Pending(
                rs.getString("email"), rs.getString("role"), rs.getString("full_name"),
                rs.getObject("expires_at", OffsetDateTime.class))).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Registreringslänken är ogiltig eller har gått ut."));
    }

    @Transactional
    public void activate(String token, String password) {
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new ResponseStatusException(BAD_REQUEST, "Välj ett lösenord med 12–128 tecken.");
        }
        String tokenHash = hash(token);
        var account = jdbc.sql("""
                SELECT email, role FROM registration_tokens
                WHERE token_hash = :hash AND expires_at > now() FOR UPDATE
                """).param("hash", tokenHash).query((rs, row) ->
                new Account(rs.getString("email"), rs.getString("role"))).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Registreringslänken är ogiltig eller har gått ut."));
        jdbc.sql("""
                UPDATE portal_accounts SET password_hash = :password
                WHERE email = :email AND role = :role
                """).param("password", LegacyPassword.hash(password))
                .param("email", account.email()).param("role", account.role()).update();
        jdbc.sql("DELETE FROM registration_tokens WHERE email = :email AND role = :role")
                .param("email", account.email()).param("role", account.role()).update();
    }

    private static String hash(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) {
            throw new ResponseStatusException(NOT_FOUND);
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private record Account(String email, String role) {}
    public record Invitation(String email, String registrationLink, boolean mailSent) {}
    public record Pending(String email, String role, String fullName, OffsetDateTime expiresAt) {}
}
