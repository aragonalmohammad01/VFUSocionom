package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class StudentCsvService {
    private static final int MAX_BYTES = 2 * 1024 * 1024;

    public List<AdminStudentService.NewStudent> preview(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw bad("Välj en CSV-fil på högst 2 MB.");
        }
        String content = new String(file.getBytes(), StandardCharsets.UTF_8).replaceFirst("^\uFEFF", "");
        char delimiter = content.lines().findFirst().orElse("").chars().filter(c -> c == ';').count() >=
                content.lines().findFirst().orElse("").chars().filter(c -> c == ',').count() ? ';' : ',';
        try (CSVParser csv = CSVFormat.DEFAULT.builder().setDelimiter(delimiter).setHeader()
                .setSkipHeaderRecord(true).setIgnoreSurroundingSpaces(true).get().parse(new StringReader(content))) {
            Map<String, Integer> columns = new HashMap<>();
            csv.getHeaderMap().forEach((header, index) -> columns.put(normalize(header), index));
            int emailColumn = column(columns, "email", "epost", "epostadress", "studentid");
            int nameColumn = column(columns, "namn", "name", "fullnamn", "fullname");
            int yearColumn = column(columns, "fodelsear", "birthyear", "birthyearofstudent");
            var students = new ArrayList<AdminStudentService.NewStudent>();
            for (var row : csv) {
                if (students.size() >= 5000) throw bad("Filen innehåller för många studenter.");
                if (row.size() <= Math.max(emailColumn, Math.max(nameColumn, yearColumn))) {
                    throw bad("Rad " + row.getRecordNumber() + " saknar uppgifter.");
                }
                String email = row.get(emailColumn).strip();
                String name = row.get(nameColumn).strip();
                String yearText = row.get(yearColumn).strip();
                int year;
                try {
                    year = Integer.parseInt(yearText);
                } catch (NumberFormatException exception) {
                    throw bad("Rad " + row.getRecordNumber() + " har ett ogiltigt födelseår.");
                }
                if (email.isBlank() || name.isBlank() || year < 1000 || year > 9999) {
                    throw bad("Rad " + row.getRecordNumber() + " har ogiltiga studentuppgifter.");
                }
                students.add(new AdminStudentService.NewStudent(email, name, year));
            }
            if (students.isEmpty()) throw bad("Filen innehåller inga studenter.");
            return List.copyOf(students);
        } catch (IllegalArgumentException exception) {
            throw bad("CSV-filen kunde inte läsas.");
        }
    }

    private static int column(Map<String, Integer> columns, String... names) {
        for (String name : names) if (columns.containsKey(name)) return columns.get(name);
        throw bad("CSV-filen måste ha kolumner för namn, e-post och födelseår.");
    }

    private static String normalize(String text) {
        String ascii = Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return ascii.replaceAll("[^a-z0-9]", "");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(BAD_REQUEST, message);
    }
}
