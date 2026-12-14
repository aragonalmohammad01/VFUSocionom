package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class RoleHomeController {
    @GetMapping("/api/portal/{role}")
    ResponseEntity<RoleHome> home(@PathVariable String role, HttpServletRequest request) {
        PortalSession session = PortalSession.current(request);
        if (session == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).build();
        }
        if (!session.role().home().equals("/" + role + "/")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).cacheControl(CacheControl.noStore()).build();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new RoleHome(session.role().title(), session.email()));
    }

    record RoleHome(String title, String email) {}
}
