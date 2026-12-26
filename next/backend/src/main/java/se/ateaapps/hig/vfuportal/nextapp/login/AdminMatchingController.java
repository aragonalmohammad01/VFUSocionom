package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.admin.MatchingService;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/admin/matching")
class AdminMatchingController {
    private final MatchingService matching;

    AdminMatchingController(MatchingService matching) {
        this.matching = matching;
    }

    @GetMapping
    ResponseEntity<MatchingService.Overview> overview(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(matching.overview());
    }

    @PostMapping(path = "/confirm", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> confirm(HttpServletRequest request, @RequestBody List<MatchingService.Selection> selections) {
        admin(request);
        matching.confirm(selections);
        return updated();
    }

    @PostMapping(path = "/manual", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> manual(HttpServletRequest request, @RequestBody MatchingService.Selection selection) {
        admin(request);
        matching.manual(selection);
        return updated();
    }

    @DeleteMapping("/{email}")
    ResponseEntity<Void> remove(HttpServletRequest request, @PathVariable String email) {
        admin(request);
        matching.remove(email);
        return updated();
    }

    @PostMapping("/notices")
    ResponseEntity<MatchingService.NoticeResult> notices(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(matching.sendNotices());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> statusError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).cacheControl(CacheControl.noStore())
                .body(exception.getBody());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemDetail> formatError() {
        return statusError(new ResponseStatusException(BAD_REQUEST, "Ange giltiga matchningsuppgifter."));
    }

    private static void admin(HttpServletRequest request) {
        PortalSession session = PortalSession.current(request);
        if (session == null) throw new ResponseStatusException(UNAUTHORIZED);
        if (session.role() != PortalRole.ADMIN || !LoginController.sameOrigin(request)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
    }

    private static ResponseEntity<Void> updated() {
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
