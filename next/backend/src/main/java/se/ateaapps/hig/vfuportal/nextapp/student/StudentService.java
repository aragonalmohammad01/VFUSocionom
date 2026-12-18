package se.ateaapps.hig.vfuportal.nextapp.student;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.*;

@Service
public class StudentService {
    public static final int MAX_PDF_SIZE = 5 * 1024 * 1024;
    private static final String PHONE_MESSAGE = "Ange ett telefonnummer med siffror, till exempel 0701234567 eller +46701234567.";
    private final StudentRepository repository;
    private final String dataProcessingNotice;

    StudentService(StudentRepository repository,
                   @Value("${vfu.student.data-processing-notice:}") String notice,
                   @Value("${vfu.dev.accounts:false}") boolean devAccounts) {
        this.repository = repository;
        this.dataProcessingNotice = notice.isBlank() && devAccounts
                ? "Detta är en testmiljö. Använd enbart påhittade uppgifter i ansökan."
                : notice.strip();
    }

    @Transactional(readOnly = true)
    public View view(String email) {
        Profile profile = profile(email, false);
        var application = repository.application(email).orElse(null);
        if (application == null) {
            return new View(State.NEW, profile, repository.regions(), dataProcessingNotice, null,
                    List.of(), 0, List.of(), null, false);
        }

        var summary = new ApplicationSummary(application.region(), application.personalLetter(), application.hasAttachment());
        if (!application.submitted()) {
            var units = repository.units(application.regionId());
            return new View(State.CHOOSE_VFU, profile, List.of(), null, summary, units,
                    requiredPreferences(units.size()), List.of(), null, !application.locked());
        }

        var placement = repository.publishedPlacement(application.id())
                .map(row -> new Assignment(row.name(), row.municipality(), repository.supervisors(row.placeId())))
                .orElse(null);
        return new View(State.STATUS, profile, List.of(), null, summary, List.of(), 0,
                repository.preferences(application.id()), placement, !application.locked());
    }

    @Transactional
    public void register(String email, Registration registration, byte[] pdf) {
        profile(email, true);
        if (repository.application(email).isPresent()) {
            throw conflict("Du har redan registrerat din ansökan.");
        }
        if (dataProcessingNotice.isBlank()) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Information om personuppgifter saknas.");
        }
        if (!repository.regionExists(registration.regionId())) {
            throw badRequest("Välj en giltig studieort.");
        }
        var letter = validateLetter(registration.personalLetter());
        validatePdf(pdf);
        long id = repository.register(email, registration.regionId(), registration.phoneNumber(), letter);
        if (pdf != null) repository.saveAttachment(id, pdf);
    }

    @Transactional
    public void submit(String email, List<Long> choices) {
        var application = lockApplication(email);
        if (application.submitted() || application.locked()) {
            throw conflict("Ansökan tar inte längre emot VFU-val.");
        }
        var available = repository.units(application.regionId()).stream().map(Unit::id).collect(Collectors.toSet());
        int required = requiredPreferences(available.size());
        if (required == 0) throw conflict("Det finns inga tillgängliga verksamheter för din studieort.");
        if (choices == null || choices.size() != required) {
            throw badRequest("Välj " + required + " verksamheter.");
        }
        if (new HashSet<>(choices).size() != choices.size() || !available.containsAll(choices)) {
            throw badRequest("Välj olika verksamheter som är tillgängliga för din studieort.");
        }
        repository.submit(application.id(), choices);
    }

    @Transactional
    public void updateLetter(String email, Letter letter, byte[] pdf) {
        var application = editableApplication(email);
        var content = validateLetter(letter.personalLetter());
        validatePdf(pdf);
        if (pdf != null && letter.removeAttachment()) throw badRequest("Välj antingen att ta bort eller ersätta bilagan.");
        repository.updateLetter(application.id(), content);
        if (pdf != null) repository.saveAttachment(application.id(), pdf);
        if (letter.removeAttachment()) repository.deleteAttachment(application.id());
    }

    @Transactional(readOnly = true)
    public byte[] attachment(String email) {
        var application = repository.application(email).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        return repository.attachment(application.id()).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @Transactional
    public void restart(String email) {
        var application = lockApplication(email);
        if (application.locked()) {
            throw conflict("Ansökan är låst och kan inte göras om.");
        }
        repository.restart(application.id());
    }

    public int maxPreferences() {
        return repository.maxPreferences();
    }

    public void updateMaxPreferences(int max) {
        repository.updateMaxPreferences(max);
    }

    private int requiredPreferences(int available) {
        return Math.min(repository.maxPreferences(), available);
    }

    private Profile profile(String email, boolean lock) {
        return repository.profile(email, lock).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Din studentprofil saknas. Kontakta VFU-ansvarig."));
    }

    private StudentRepository.Application lockApplication(String email) {
        profile(email, true);
        repository.lockApplication(email);
        return repository.application(email).orElseThrow(() -> conflict("Registrera ansökan först."));
    }

    private StudentRepository.Application editableApplication(String email) {
        var application = lockApplication(email);
        if (!application.submitted() || application.locked()) {
            throw conflict("Ansökan kan inte ändras i det här steget.");
        }
        return application;
    }

    private static String validateLetter(String letter) {
        if (letter == null || letter.length() > 10_000 || letter.indexOf(0) >= 0
                || letter.strip().codePoints().limit(2).count() < 2) {
            throw badRequest("Skriv ett personligt brev på mellan 2 och 10 000 tecken.");
        }
        return letter;
    }

    private static void validatePdf(byte[] pdf) {
        if (pdf == null) return;
        if (pdf.length < 5 || pdf.length > MAX_PDF_SIZE
                || !new String(pdf, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")
                || !new String(pdf, Math.max(0, pdf.length - 1024), Math.min(pdf.length, 1024),
                    StandardCharsets.ISO_8859_1).stripTrailing().endsWith("%%EOF")) {
            throw badRequest("Bilagan måste vara en PDF på högst 5 MB.");
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(BAD_REQUEST, message);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(CONFLICT, message);
    }

    public enum State { NEW, CHOOSE_VFU, STATUS }
    public record Profile(String email, String fullName, int birthYear, String phoneNumber) {}
    public record Region(long id, String name) {}
    public record Unit(long id, String name, String municipality, String description) {}
    public record Preference(int priority, String name, String municipality) {}
    public record Supervisor(String fullName, String email) {}
    public record Assignment(String name, String municipality, List<Supervisor> supervisors) {}
    public record ApplicationSummary(String region, String personalLetter, boolean hasAttachment) {}
    public record View(State state, Profile profile, List<Region> regions, String dataProcessingNotice,
                       ApplicationSummary application, List<Unit> units, int requiredPreferences,
                       List<Preference> preferences, Assignment assignment, boolean editable) {}
    public record Registration(
            @NotNull(message = "Välj en giltig studieort.")
            @Positive(message = "Välj en giltig studieort.") Long regionId,
            @Size(max = 80, message = PHONE_MESSAGE)
            @Pattern(regexp = "(?:[+]?[0-9]+(?:[ -][0-9]+)*)?", message = PHONE_MESSAGE) String phoneNumber,
            String personalLetter,
            @AssertTrue(message = "Bekräfta att du har läst informationen om personuppgifter.") boolean acceptedDataProcessing) {
        public Registration {
            phoneNumber = phoneNumber == null ? "" : phoneNumber.replaceAll("^ +| +$", "");
        }
    }
    public record Letter(String personalLetter, boolean removeAttachment) {}
}
