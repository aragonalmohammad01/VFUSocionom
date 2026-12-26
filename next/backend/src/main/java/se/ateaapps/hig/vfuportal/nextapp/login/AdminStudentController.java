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
import se.ateaapps.hig.vfuportal.nextapp.admin.AdminStudentService;
import se.ateaapps.hig.vfuportal.nextapp.admin.StudentCsvService;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/admin/students")
class AdminStudentController {
    private final AdminStudentService students;
    private final StudentCsvService csv;

    AdminStudentController(AdminStudentService students, StudentCsvService csv) {
        this.students = students;
        this.csv = csv;
    }

    @GetMapping
    ResponseEntity<AdminStudentService.Overview> list(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(students.overview());
    }

    @GetMapping("/{email}")
    ResponseEntity<AdminStudentService.Detail> detail(HttpServletRequest request, @PathVariable String email) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(students.detail(email));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AdminStudentService.Created> add(HttpServletRequest request,
                                                    @Valid @RequestBody AdminStudentService.NewStudent input) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(students.add(input));
    }

    @PostMapping(path = "/csv/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<List<AdminStudentService.NewStudent>> preview(HttpServletRequest request,
                                                                 @RequestPart("file") MultipartFile file) throws IOException {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(csv.preview(file));
    }

    @PostMapping(path = "/csv/import", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AdminStudentService.ImportResult> importStudents(HttpServletRequest request,
                                    @RequestBody List<AdminStudentService.NewStudent> rows) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(students.importStudents(rows));
    }

    @DeleteMapping("/{email}")
    ResponseEntity<Void> delete(HttpServletRequest request, @PathVariable String email) {
        admin(request);
        students.delete(email);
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
        return statusError(new ResponseStatusException(BAD_REQUEST, "Ange giltiga studentuppgifter."));
    }

    private static void admin(HttpServletRequest request) {
        PortalSession session = PortalSession.current(request);
        if (session == null) throw new ResponseStatusException(UNAUTHORIZED);
        if (session.role() != PortalRole.ADMIN || !LoginController.sameOrigin(request)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
    }
}
