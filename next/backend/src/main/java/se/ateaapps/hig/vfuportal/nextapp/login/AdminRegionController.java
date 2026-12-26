package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.admin.RegionService;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/admin/regions")
class AdminRegionController {
    private final RegionService regions;

    AdminRegionController(RegionService regions) {
        this.regions = regions;
    }

    @GetMapping
    ResponseEntity<List<RegionService.Region>> list(HttpServletRequest request) {
        admin(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(regions.regions());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> addRegion(HttpServletRequest request, @Valid @RequestBody Name input) {
        admin(request);
        regions.addRegion(input.name());
        return updated();
    }

    @DeleteMapping("/{regionId}")
    ResponseEntity<Void> deleteRegion(HttpServletRequest request, @PathVariable long regionId) {
        admin(request);
        regions.deleteRegion(regionId);
        return updated();
    }

    @PostMapping(path = "/{regionId}/municipalities", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> addMunicipality(HttpServletRequest request, @PathVariable long regionId,
                                         @Valid @RequestBody Name input) {
        admin(request);
        regions.addMunicipality(regionId, input.name());
        return updated();
    }

    @DeleteMapping("/{regionId}/municipalities/{municipalityId}")
    ResponseEntity<Void> deleteMunicipality(HttpServletRequest request, @PathVariable long regionId,
                                            @PathVariable long municipalityId) {
        admin(request);
        regions.deleteMunicipality(regionId, municipalityId);
        return updated();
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
        return statusError(new ResponseStatusException(BAD_REQUEST, "Ange ett giltigt namn."));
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

    record Name(@NotBlank(message = "Ange ett namn.")
                @Pattern(regexp = "[\\p{L}]{2,}", message = "Ange minst två bokstäver utan mellanslag eller siffror.")
                @Size(max = 100, message = "Namnet får vara högst 100 tecken.") String name) {
        Name {
            if (name != null) name = name.strip();
        }
    }
}
