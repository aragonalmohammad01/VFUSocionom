package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.admin.CoordinatorService;
import se.ateaapps.hig.vfuportal.nextapp.admin.RegistrationService;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/admin/coordinators")
class AdminCoordinatorController {
    private final CoordinatorService coordinators;

    AdminCoordinatorController(CoordinatorService coordinators) {
        this.coordinators = coordinators;
    }

    @GetMapping
    ResponseEntity<List<CoordinatorService.Coordinator>> all(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(coordinators.all());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<RegistrationService.Invitation> add(HttpServletRequest request,
                                                       @Valid @RequestBody CoordinatorService.NewCoordinator input) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(coordinators.add(input));
    }

    @PostMapping("/{email}/invitation")
    ResponseEntity<RegistrationService.Invitation> resend(HttpServletRequest request, @PathVariable String email) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(coordinators.resend(email));
    }

    @DeleteMapping("/{email}")
    ResponseEntity<Void> delete(HttpServletRequest request, @PathVariable String email) {
        admin(request);
        coordinators.delete(email);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> statusError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).cacheControl(CacheControl.noStore())
                .body(exception.getBody());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> validationError(MethodArgumentNotValidException exception) {
        return statusError(new ResponseStatusException(BAD_REQUEST,
                exception.getBindingResult().getAllErrors().getFirst().getDefaultMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemDetail> formatError() {
        return statusError(new ResponseStatusException(BAD_REQUEST, "Ange giltiga uppgifter."));
    }

    private static void admin(HttpServletRequest request) {
        PortalSession session = PortalSession.current(request);
        if (session == null) throw new ResponseStatusException(UNAUTHORIZED);
        if (session.role() != PortalRole.ADMIN || !LoginController.sameOrigin(request)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
    }
}
