package se.ateaapps.hig.vfuportal.nextapp.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

import static org.springframework.http.HttpStatus.*;

@Service
public class CoordinatorService {
    private final CoordinatorRepository repository;
    private final RegistrationService registration;

    CoordinatorService(CoordinatorRepository repository, RegistrationService registration) {
        this.repository = repository;
        this.registration = registration;
    }

    @Transactional(readOnly = true)
    public List<Coordinator> all() {
        return repository.all();
    }

    @Transactional
    public RegistrationService.Invitation add(NewCoordinator input) {
        if (!repository.regionExists(input.regionId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Välj en giltig studieort.");
        }
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        String name = input.fullName().strip();
        try {
            repository.add(email, name, input.phoneNumber() == null ? "" : input.phoneNumber().strip(), input.regionId());
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Samordnaren finns redan.");
        }
        return registration.invite(email, name, "VFU_SAMORDNARE");
    }

    @Transactional
    public RegistrationService.Invitation resend(String email) {
        var coordinator = repository.find(email).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (coordinator.activated()) throw new ResponseStatusException(CONFLICT, "Kontot är redan aktiverat.");
        return registration.invite(email, coordinator.fullName(), "VFU_SAMORDNARE");
    }

    @Transactional
    public void delete(String email) {
        if (repository.find(email).isEmpty()) throw new ResponseStatusException(NOT_FOUND);
        repository.delete(email);
    }

    public record Coordinator(String email, String fullName, String phoneNumber,
                              long regionId, String region, boolean activated) {}
    public record NewCoordinator(@NotBlank(message = "Ange e-postadress.")
                                 @Email(message = "Ange en giltig e-postadress.") String email,
                                 @NotBlank(message = "Ange namn.")
                                 @Size(max = 255, message = "Namnet är för långt.") String fullName,
                                 String phoneNumber,
                                 @NotNull(message = "Välj studieort.")
                                 @Positive(message = "Välj studieort.") Long regionId) {}
}
