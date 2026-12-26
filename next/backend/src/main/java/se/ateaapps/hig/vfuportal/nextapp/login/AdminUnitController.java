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
import se.ateaapps.hig.vfuportal.nextapp.admin.RegistrationService;
import se.ateaapps.hig.vfuportal.nextapp.admin.UnitService;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/admin")
class AdminUnitController {
    private final UnitService units;

    AdminUnitController(UnitService units) {
        this.units = units;
    }

    @GetMapping("/units")
    ResponseEntity<List<UnitService.Unit>> all(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(units.all());
    }

    @PostMapping(path = "/units", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Id> add(HttpServletRequest request, @Valid @RequestBody UnitService.NewUnit input) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Id(units.add(input)));
    }

    @PutMapping(path = "/units/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> update(HttpServletRequest request, @PathVariable long id,
                                @Valid @RequestBody UnitService.EditUnit input) {
        admin(request);
        units.update(id, input);
        return updated();
    }

    @DeleteMapping("/units/{id}")
    ResponseEntity<Void> delete(HttpServletRequest request, @PathVariable long id) {
        admin(request);
        units.delete(id);
        return updated();
    }

    @PostMapping("/units/{id}/places")
    ResponseEntity<Id> addPlace(HttpServletRequest request, @PathVariable long id) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Id(units.addPlace(id)));
    }

    @DeleteMapping("/places/{id}")
    ResponseEntity<Void> deletePlace(HttpServletRequest request, @PathVariable long id) {
        admin(request);
        units.deletePlace(id);
        return updated();
    }

    @PutMapping(path = "/places/{id}/reserved", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> reserved(HttpServletRequest request, @PathVariable long id,
                                  @RequestBody UnitService.Reserved input) {
        admin(request);
        units.reserve(id, input);
        return updated();
    }

    @PostMapping(path = "/places/{id}/supervisors", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<RegistrationService.Invitation> addSupervisor(HttpServletRequest request, @PathVariable long id,
                                  @Valid @RequestBody UnitService.NewSupervisor input) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(units.addSupervisor(id, input));
    }

    @DeleteMapping("/places/{id}/supervisors/{email}")
    ResponseEntity<Void> removeSupervisor(HttpServletRequest request, @PathVariable long id,
                                          @PathVariable String email) {
        admin(request);
        units.removeSupervisor(id, email);
        return updated();
    }

    @PutMapping(path = "/supervisors/{email}/phone", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> updatePhone(HttpServletRequest request, @PathVariable String email,
                                     @Valid @RequestBody UnitService.Phone input) {
        admin(request);
        units.updateSupervisorPhone(email, input);
        return updated();
    }

    @GetMapping("/supervisors")
    ResponseEntity<List<UnitService.Supervisor>> supervisors(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(units.supervisors());
    }

    @PostMapping("/supervisors/{email}/invitation")
    ResponseEntity<RegistrationService.Invitation> invite(HttpServletRequest request, @PathVariable String email) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(units.resendSupervisor(email));
    }

    @PostMapping("/supervisors/invitations")
    ResponseEntity<List<RegistrationService.Invitation>> inviteAll(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(units.resendAllSupervisors());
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

    private static ResponseEntity<Void> updated() {
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    record Id(long id) {}
}
