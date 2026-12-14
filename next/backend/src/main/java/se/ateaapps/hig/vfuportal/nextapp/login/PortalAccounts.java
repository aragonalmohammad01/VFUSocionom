package se.ateaapps.hig.vfuportal.nextapp.login;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.EnumMap;
import java.util.Map;

@Repository
class PortalAccounts {
    private final JdbcClient jdbc;

    PortalAccounts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Map<PortalRole, String> passwordHashesFor(String email) {
        return jdbc.sql("SELECT role, password_hash FROM portal_accounts WHERE email = :email")
                .param("email", email)
                .query((row, index) -> new AccountPassword(
                        PortalRole.valueOf(row.getString("role")), row.getString("password_hash")))
                .list().stream()
                .collect(() -> new EnumMap<>(PortalRole.class),
                        (hashes, account) -> hashes.put(account.role(), account.hash()), Map::putAll);
    }

    private record AccountPassword(PortalRole role, String hash) {}
}
