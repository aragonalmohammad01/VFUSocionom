package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.admin.RegistrationService;

import static org.springframework.http.HttpStatus.FORBIDDEN;

@RestController
@RequestMapping("/api/activation/{token}")
class RegistrationController {
    private final RegistrationService registration;

    RegistrationController(RegistrationService registration) {
        this.registration = registration;
    }

    @GetMapping
    ResponseEntity<RegistrationService.Pending> pending(@PathVariable String token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(registration.pending(token));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> activate(@PathVariable String token, @RequestBody Password input,
                                  HttpServletRequest request) {
        if (!LoginController.sameOrigin(request)) throw new ResponseStatusException(FORBIDDEN);
        registration.activate(token, input.password());
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> statusError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).cacheControl(CacheControl.noStore())
                .body(exception.getBody());
    }

    record Password(String password) {}
}
