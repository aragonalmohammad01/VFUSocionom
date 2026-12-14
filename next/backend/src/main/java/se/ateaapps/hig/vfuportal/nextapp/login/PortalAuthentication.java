package se.ateaapps.hig.vfuportal.nextapp.login;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;

@Service
class PortalAuthentication {
    private final PortalAccounts accounts;

    PortalAuthentication(PortalAccounts accounts) {
        this.accounts = accounts;
    }

    Optional<PortalRole> authenticate(String email, String password) {
        Map<PortalRole, String> hashes = accounts.passwordHashesFor(email);
        for (PortalRole role : PortalRole.values()) {
            if (LegacyPassword.matches(password, hashes.get(role))) {
                return Optional.of(role);
            }
        }
        return Optional.empty();
    }
}
