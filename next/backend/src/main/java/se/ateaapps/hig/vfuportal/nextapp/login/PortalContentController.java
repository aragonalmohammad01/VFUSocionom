package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.admin.ContentService;

import java.io.IOException;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api")
class PortalContentController {
    private final ContentService content;

    PortalContentController(ContentService content) {
        this.content = content;
    }

    @GetMapping("/admin/content/{key}")
    ResponseEntity<ContentService.Page> adminPage(HttpServletRequest request, @PathVariable String key) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(content.page(key));
    }

    @PutMapping(path = "/admin/content/{key}", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> save(HttpServletRequest request, @PathVariable String key,
                              @RequestBody ContentService.Page input) {
        admin(request);
        content.save(key, input);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping("/content/{key}")
    ResponseEntity<ContentService.Page> userPage(HttpServletRequest request, @PathVariable String key) {
        PortalSession session = current(request);
        if (session.role() != PortalRole.ADMIN && !allowed(session.role(), key)) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(content.page(key));
    }

    @GetMapping("/content/supervisor-files")
    ResponseEntity<List<ContentService.FileInfo>> userFiles(HttpServletRequest request) {
        PortalSession session = current(request);
        if (session.role() != PortalRole.ADMIN && session.role() != PortalRole.HANDLEDARE) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(content.files());
    }

    @GetMapping("/content/supervisor-files/{id}")
    ResponseEntity<byte[]> download(HttpServletRequest request, @PathVariable long id) {
        PortalSession session = current(request);
        if (session.role() != PortalRole.ADMIN && session.role() != PortalRole.HANDLEDARE) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        var file = content.download(id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.filename()).build().toString())
                .header("X-Content-Type-Options", "nosniff").body(file.content());
    }

    @PostMapping(path = "/admin/supervisor-files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<ContentService.FileInfo> upload(HttpServletRequest request,
                                                   @RequestPart("file") MultipartFile file) throws IOException {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(content.addFile(file));
    }

    @DeleteMapping("/admin/supervisor-files/{id}")
    ResponseEntity<Void> deleteFile(HttpServletRequest request, @PathVariable long id) {
        admin(request);
        content.deleteFile(id);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> statusError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).cacheControl(CacheControl.noStore())
                .body(exception.getBody());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ProblemDetail> fileTooLarge() {
        return statusError(new ResponseStatusException(PAYLOAD_TOO_LARGE, "Filen får vara högst 10 MB."));
    }

    private static PortalSession current(HttpServletRequest request) {
        PortalSession session = PortalSession.current(request);
        if (session == null) throw new ResponseStatusException(UNAUTHORIZED);
        if (!LoginController.sameOrigin(request)) throw new ResponseStatusException(FORBIDDEN);
        return session;
    }

    private static void admin(HttpServletRequest request) {
        if (current(request).role() != PortalRole.ADMIN) throw new ResponseStatusException(FORBIDDEN);
    }

    private static boolean allowed(PortalRole role, String key) {
        return role == PortalRole.STUDENT && (key.equals("student_first") || key.equals("student_status"))
                || role == PortalRole.HANDLEDARE && key.equals("supervisor_first")
                || role == PortalRole.VFU_SAMORDNARE && key.equals("coordinator_first");
    }
}
