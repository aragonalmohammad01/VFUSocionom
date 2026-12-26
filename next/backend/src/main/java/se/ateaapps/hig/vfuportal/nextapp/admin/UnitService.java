package se.ateaapps.hig.vfuportal.nextapp.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;

import static org.springframework.http.HttpStatus.*;

@Service
public class UnitService {
    private final UnitRepository repository;
    private final RegistrationService registration;

    UnitService(UnitRepository repository, RegistrationService registration) {
        this.repository = repository;
        this.registration = registration;
    }

    @Transactional(readOnly = true)
    public List<Unit> all() {
        return repository.all();
    }

    @Transactional
    public long add(NewUnit input) {
        if (!repository.municipalityInRegion(input.municipalityId(), input.regionId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Välj en kommun som hör till studieorten.");
        }
        return repository.addUnit(input.name().strip(), input.municipalityId(),
                input.description() == null ? "" : input.description().strip(), input.slots());
    }

    @Transactional
    public void update(long id, EditUnit input) {
        unit(id);
        repository.updateUnit(id, input.name().strip(), input.description() == null ? "" : input.description().strip());
    }

    @Transactional
    public void delete(long id) {
        unit(id);
        if (repository.unitHasStudentData(id) || repository.unitHasSupervisors(id)) {
            throw new ResponseStatusException(CONFLICT, "Verksamheten används av studentval, placeringar eller handledare.");
        }
        try {
            repository.deleteUnit(id);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Verksamheten används och kan inte tas bort.");
        }
    }

    @Transactional
    public int deleteMany(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.size() != new HashSet<>(ids).size()) {
            throw new ResponseStatusException(BAD_REQUEST, "Välj olika verksamheter att ta bort.");
        }
        for (Long id : ids) {
            if (id == null) throw new ResponseStatusException(BAD_REQUEST, "Välj giltiga verksamheter.");
            unit(id);
            if (repository.unitHasStudentData(id) || repository.unitHasSupervisors(id)) {
                throw new ResponseStatusException(CONFLICT, "En vald verksamhet används av studenter eller handledare.");
            }
        }
        ids.forEach(repository::deleteUnit);
        return ids.size();
    }

    @Transactional
    public int deleteAllUnused() {
        var ids = repository.all().stream().map(Unit::id)
                .filter(id -> !repository.unitHasStudentData(id) && !repository.unitHasSupervisors(id)).toList();
        ids.forEach(repository::deleteUnit);
        return ids.size();
    }

    @Transactional(readOnly = true)
    public List<Unit> bulkCandidates() {
        return repository.all().stream()
                .filter(unit -> !repository.unitHasStudentData(unit.id()) && !repository.unitHasSupervisors(unit.id()))
                .toList();
    }

    @Transactional
    public int deleteAllSupervisors() {
        return repository.deleteAllSupervisors();
    }

    @Transactional
    public long addPlace(long unitId) {
        unit(unitId);
        return repository.addPlace(unitId);
    }

    @Transactional
    public void deletePlace(long placeId) {
        place(placeId);
        if (repository.placeHasStudent(placeId) || repository.placeHasSupervisor(placeId)) {
            throw new ResponseStatusException(CONFLICT, "Platsen har en student eller handledare och kan inte tas bort.");
        }
        repository.deletePlace(placeId);
    }

    @Transactional
    public void reserve(long placeId, Reserved input) {
        place(placeId);
        repository.setReserved(placeId, input.reserved());
    }

    @Transactional
    public RegistrationService.Invitation addSupervisor(long placeId, NewSupervisor input) {
        place(placeId);
        String email = input.email().strip().toLowerCase(Locale.ROOT);
        String name = input.fullName().strip();
        if (repository.supervisorOnPlace(email, placeId)) {
            throw new ResponseStatusException(CONFLICT, "Handledaren är redan kopplad till platsen.");
        }
        try {
            repository.addSupervisor(email, name,
                    input.phoneNumber() == null ? "" : input.phoneNumber().strip(), placeId);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Handledaren kunde inte läggas till.");
        }
        var supervisor = repository.supervisor(email).orElseThrow();
        return supervisor.activated() ? new RegistrationService.Invitation(email, null, false)
                : registration.invite(email, name, "HANDLEDARE");
    }

    @Transactional
    public void updateSupervisorPhone(String email, Phone input) {
        if (repository.supervisor(email).isEmpty()) throw new ResponseStatusException(NOT_FOUND);
        repository.updateSupervisorPhone(email, input.phoneNumber().strip());
    }

    @Transactional
    public void removeSupervisor(long placeId, String email) {
        place(placeId);
        if (!repository.supervisorOnPlace(email, placeId)) throw new ResponseStatusException(NOT_FOUND);
        repository.removeSupervisor(placeId, email);
    }

    @Transactional(readOnly = true)
    public List<Supervisor> supervisors() {
        return repository.supervisors();
    }

    @Transactional
    public RegistrationService.Invitation resendSupervisor(String email) {
        var supervisor = repository.supervisor(email).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (supervisor.activated()) throw new ResponseStatusException(CONFLICT, "Kontot är redan aktiverat.");
        return registration.invite(email, supervisor.fullName(), "HANDLEDARE");
    }

    @Transactional
    public List<RegistrationService.Invitation> resendAllSupervisors() {
        var invitations = new ArrayList<RegistrationService.Invitation>();
        for (var supervisor : repository.supervisors()) {
            if (!supervisor.activated()) {
                invitations.add(registration.invite(supervisor.email(), supervisor.fullName(), "HANDLEDARE"));
            }
        }
        return List.copyOf(invitations);
    }

    private UnitInfo unit(long id) {
        return repository.unit(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Verksamheten finns inte."));
    }

    private PlaceInfo place(long id) {
        return repository.place(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Platsen finns inte."));
    }

    public record Supervisor(String email, String fullName, String phoneNumber, boolean activated) {}
    public record Place(long id, boolean reserved, String studentEmail, String studentName,
                        List<Supervisor> supervisors) {}
    public record Unit(long id, String name, String description, long municipalityId,
                       String municipality, String regions, List<Place> places) {}
    public record UnitInfo(long id, String name, String description, long municipalityId) {}
    public record PlaceInfo(long id, long unitId, boolean reserved) {}
    public record NewUnit(@NotBlank(message = "Ange verksamhetens namn.")
                          @Size(max = 255, message = "Namnet är för långt.") String name,
                          @NotNull(message = "Välj studieort.") @Positive Long regionId,
                          @NotNull(message = "Välj kommun.") @Positive Long municipalityId,
                          @Min(1) @Max(50) int slots,
                          @Size(max = 10000, message = "Informationen är för lång.") String description) {}
    public record EditUnit(@NotBlank(message = "Ange verksamhetens namn.")
                           @Size(max = 255) String name,
                           @Size(max = 10000) String description) {}
    public record Reserved(boolean reserved) {}
    public record NewSupervisor(@NotBlank(message = "Ange e-postadress.")
                                @Email(message = "Ange en giltig e-postadress.") String email,
                                @NotBlank(message = "Ange namn.") String fullName,
                                String phoneNumber) {}
    public record Phone(@NotBlank(message = "Ange telefonnummer.") String phoneNumber) {}
}
