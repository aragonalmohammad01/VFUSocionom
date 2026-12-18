package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.student.StudentService;

import java.io.IOException;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
class StudentPortalController {
    private final StudentService students;

    StudentPortalController(StudentService students) {
        this.students = students;
    }

    @GetMapping("/api/student/application")
    ResponseEntity<StudentService.View> view(HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(students.view(account(request, PortalRole.STUDENT)));
    }

    @PostMapping(path = "/api/student/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<Void> register(HttpServletRequest request,
                                  @Valid @RequestPart("registration") StudentService.Registration registration,
                                  @RequestPart(value = "attachment", required = false) MultipartFile attachment) throws IOException {
        students.register(account(request, PortalRole.STUDENT), registration, pdf(attachment));
        return updated();
    }

    @PostMapping(path = "/api/student/preferences", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> submit(HttpServletRequest request, @Valid @RequestBody Preferences preferences) {
        students.submit(account(request, PortalRole.STUDENT), preferences.unitIds());
        return updated();
    }

    @PutMapping(path = "/api/student/letter", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<Void> updateLetter(HttpServletRequest request, @RequestPart("letter") StudentService.Letter letter,
                                     @RequestPart(value = "attachment", required = false) MultipartFile attachment) throws IOException {
        students.updateLetter(account(request, PortalRole.STUDENT), letter, pdf(attachment));
        return updated();
    }

    @GetMapping("/api/student/attachment")
    ResponseEntity<byte[]> attachment(HttpServletRequest request) {
        byte[] pdf = students.attachment(account(request, PortalRole.STUDENT));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("personligt-brev.pdf").build().toString())
                .header("X-Content-Type-Options", "nosniff").body(pdf);
    }

    @DeleteMapping("/api/student/application")
    ResponseEntity<Void> restart(HttpServletRequest request) {
        students.restart(account(request, PortalRole.STUDENT));
        return updated();
    }

    @GetMapping("/api/admin/student-settings")
    ResponseEntity<Settings> settings(HttpServletRequest request) {
        account(request, PortalRole.ADMIN);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Settings(students.maxPreferences()));
    }

    @PutMapping(path = "/api/admin/student-settings", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> updateSettings(HttpServletRequest request, @Valid @RequestBody Settings settings) {
        account(request, PortalRole.ADMIN);
        students.updateMaxPreferences(settings.maxPreferences());
        return updated();
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> statusError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).cacheControl(CacheControl.noStore()).body(exception.getBody());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> validationError(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getAllErrors().getFirst().getDefaultMessage();
        return statusError(new ResponseStatusException(BAD_REQUEST, message));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestPartException.class})
    ResponseEntity<ProblemDetail> invalidRequest() {
        return statusError(new ResponseStatusException(BAD_REQUEST, "De inskickade uppgifterna har fel format."));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ProblemDetail> uploadTooLarge() {
        return statusError(new ResponseStatusException(PAYLOAD_TOO_LARGE, "Bilagan får vara högst 5 MB."));
    }

    private static byte[] pdf(MultipartFile file) throws IOException {
        if (file == null) return null;
        if (file.getSize() > StudentService.MAX_PDF_SIZE) {
            throw new ResponseStatusException(PAYLOAD_TOO_LARGE, "Bilagan får vara högst 5 MB.");
        }
        return file.getBytes();
    }

    private static String account(HttpServletRequest request, PortalRole role) {
        PortalSession session = PortalSession.current(request);
        if (session == null) throw new ResponseStatusException(UNAUTHORIZED);
        if (session.role() != role || !LoginController.sameOrigin(request)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        return session.email();
    }

    private static ResponseEntity<Void> updated() {
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    record Preferences(@NotEmpty(message = "Välj minst en verksamhet.")
                       List<@NotNull(message = "Välj en giltig verksamhet.")
                            @Positive(message = "Välj en giltig verksamhet.") Long> unitIds) {}
    record Settings(@Positive(message = "Ange minst ett önskemål.") int maxPreferences) {}
}
