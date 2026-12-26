package se.ateaapps.hig.vfuportal.nextapp.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.Validator;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import se.ateaapps.hig.vfuportal.nextapp.login.LegacyPassword;

import java.util.List;
import java.util.HashSet;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class AdminStudentService {
    private final AdminStudentRepository repository;
    private final Validator validator;
    private final PortalMail mail;

    AdminStudentService(AdminStudentRepository repository, Validator validator, PortalMail mail) {
        this.repository = repository;
        this.validator = validator;
        this.mail = mail;
    }

    @Transactional(readOnly = true)
    public Overview overview() {
        var students = repository.students();
        return new Overview(students.size(), students.stream().filter(Student::registered).count(),
                students.stream().filter(Student::submitted).count(), students);
    }

    @Transactional(readOnly = true)
    public Detail detail(String email) {
        return repository.detail(email).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Studenten finns inte."));
    }

    @Transactional
    public Created add(NewStudent input) {
        validate(input);
        String email = input.email().strip().toLowerCase(java.util.Locale.ROOT);
        String name = input.fullName().strip();
        String password = LegacyPassword.newPassword();
        try {
            repository.add(email, name, input.birthYear(), LegacyPassword.hash(password));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Studenten finns redan.");
        }
        boolean sent = mail.studentAdded(name, email, password);
        return new Created(email, sent ? null : password, sent);
    }

    @Transactional
    public ImportResult importStudents(List<NewStudent> rows) {
        if (rows == null || rows.isEmpty() || rows.size() > 5000) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Välj en giltig studentlista.");
        }
        var seen = new HashSet<String>();
        for (var row : rows) {
            validate(row);
            String email = row.email().strip().toLowerCase(java.util.Locale.ROOT);
            if (!seen.add(email)) {
                throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                        "E-postadressen " + email + " finns flera gånger i filen.");
            }
        }
        var added = new java.util.ArrayList<Created>();
        int existing = 0;
        for (var row : rows) {
            String email = row.email().strip().toLowerCase(java.util.Locale.ROOT);
            if (repository.exists(email)) existing++;
            else added.add(add(row));
        }
        return new ImportResult(rows.size(), existing, List.copyOf(added));
    }

    @Transactional
    public void delete(String email) {
        if (!repository.exists(email)) throw new ResponseStatusException(NOT_FOUND, "Studenten finns inte.");
        repository.delete(email);
    }

    @Transactional
    public int deleteAll() {
        return repository.deleteAll();
    }

    private void validate(NewStudent input) {
        if (input == null || !validator.validate(input).isEmpty()) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Ange giltigt namn, e-postadress och födelseår för varje student.");
        }
    }

    public record Student(String email, String fullName, int birthYear, String phoneNumber,
                          String region, boolean registered, boolean submitted, boolean placed) {}
    public record Choice(int priority, String name, String municipality) {}
    public record Detail(String email, String fullName, int birthYear, String phoneNumber,
                         String region, String personalLetter, boolean submitted, String placement,
                         List<Choice> choices) {}
    public record Overview(long total, long registered, long submitted, List<Student> students) {}
    public record NewStudent(@NotBlank(message = "Ange studentens e-postadress.")
                             @Email(message = "Ange en giltig e-postadress.") String email,
                             @NotBlank(message = "Ange studentens namn.")
                             @Size(max = 255, message = "Namnet är för långt.") String fullName,
                             @Min(value = 1000, message = "Ange ett giltigt födelseår.")
                             @Max(value = 9999, message = "Ange ett giltigt födelseår.") int birthYear) {}
    public record Created(String email, String temporaryPassword, boolean mailSent) {}
    public record ImportResult(int rows, int existing, List<Created> added) {}
}
