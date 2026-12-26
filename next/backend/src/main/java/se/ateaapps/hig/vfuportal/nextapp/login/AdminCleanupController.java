package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.admin.AdminStudentService;
import se.ateaapps.hig.vfuportal.nextapp.admin.UnitService;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/admin/cleanup")
class AdminCleanupController {
    private final AdminStudentService students;
    private final UnitService units;

    AdminCleanupController(AdminStudentService students, UnitService units) {
        this.students = students;
        this.units = units;
    }

    @DeleteMapping("/students")
    ResponseEntity<Count> students(HttpServletRequest request) {
        admin(request);
        return result(students.deleteAll());
    }

    @DeleteMapping("/supervisors")
    ResponseEntity<Count> supervisors(HttpServletRequest request) {
        admin(request);
        return result(units.deleteAllSupervisors());
    }

    @PostMapping(path = "/units/delete", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Count> selectedUnits(HttpServletRequest request, @RequestBody List<Long> ids) {
        admin(request);
        return result(units.deleteMany(ids));
    }

    @GetMapping("/units")
    ResponseEntity<List<UnitService.Unit>> eligibleUnits(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(units.bulkCandidates());
    }

    @DeleteMapping("/units/unused")
    ResponseEntity<Count> unusedUnits(HttpServletRequest request) {
        admin(request);
        return result(units.deleteAllUnused());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> statusError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).cacheControl(CacheControl.noStore())
                .body(exception.getBody());
    }

    private static void admin(HttpServletRequest request) {
        PortalSession session = PortalSession.current(request);
        if (session == null) throw new ResponseStatusException(UNAUTHORIZED);
        if (session.role() != PortalRole.ADMIN || !LoginController.sameOrigin(request)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
    }

    private static ResponseEntity<Count> result(int count) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Count(count));
    }

    record Count(int count) {}
}
