package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.admin.SupervisorPlacementService;

import java.util.List;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@RestController
@RequestMapping("/api/portal/handledare")
class SupervisorPlacementController {
    private final SupervisorPlacementService placements;

    SupervisorPlacementController(SupervisorPlacementService placements) {
        this.placements = placements;
    }

    @GetMapping("/places")
    ResponseEntity<List<SupervisorPlacementService.Place>> places(HttpServletRequest request) {
        PortalSession session = PortalSession.current(request);
        if (session == null) throw new ResponseStatusException(UNAUTHORIZED);
        if (session.role() != PortalRole.HANDLEDARE || !LoginController.sameOrigin(request)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(placements.places(session.email()));
    }
}
