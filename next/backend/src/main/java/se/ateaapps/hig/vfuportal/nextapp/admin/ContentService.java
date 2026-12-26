package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

import static org.springframework.http.HttpStatus.*;

@Service
public class ContentService {
    private static final Set<String> KEYS = Set.of(
            "student_first", "student_status", "supervisor_first", "coordinator_first");
    private static final Safelist SAFE_HTML = Safelist.relaxed()
            .addTags("h1", "h2", "h3", "h4", "section", "div", "span")
            .addAttributes(":all", "class");
    private final JdbcClient jdbc;

    ContentService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Page page(String key) {
        validKey(key);
        String body = jdbc.sql("SELECT body FROM portal_content WHERE content_key = :key")
                .param("key", key).query(String.class).optional().orElse("");
        return new Page(key, Jsoup.clean(body, SAFE_HTML));
    }

    @Transactional
    public void save(String key, Page input) {
        validKey(key);
        if (input == null || input.body() == null || input.body().length() > 50_000) {
            throw new ResponseStatusException(BAD_REQUEST, "Texten får vara högst 50 000 tecken.");
        }
        String safe = Jsoup.clean(input.body(), SAFE_HTML);
        jdbc.sql("""
                INSERT INTO portal_content (content_key, body) VALUES (:key, :body)
                ON CONFLICT (content_key) DO UPDATE SET body = excluded.body
                """).param("key", key).param("body", safe).update();
    }

    @Transactional(readOnly = true)
    public List<FileInfo> files() {
        return jdbc.sql("SELECT id, filename, uploaded_at FROM supervisor_files ORDER BY uploaded_at DESC, id DESC")
                .query((rs, row) -> new FileInfo(rs.getLong("id"), rs.getString("filename"),
                        rs.getObject("uploaded_at", OffsetDateTime.class))).list();
    }

    @Transactional
    public FileInfo addFile(MultipartFile upload) throws IOException {
        if (upload == null || upload.isEmpty() || upload.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(BAD_REQUEST, "Välj en fil på högst 10 MB.");
        }
        String filename = upload.getOriginalFilename();
        if (filename == null || filename.isBlank()) throw new ResponseStatusException(BAD_REQUEST, "Ange filnamn.");
        filename = filename.replace('\\', '/');
        filename = filename.substring(filename.lastIndexOf('/') + 1).strip();
        if (filename.isEmpty() || filename.length() > 255 || filename.chars().anyMatch(c -> c < 32)) {
            throw new ResponseStatusException(BAD_REQUEST, "Ange ett giltigt filnamn.");
        }
        long id = jdbc.sql("""
                INSERT INTO supervisor_files (filename, content_type, content)
                VALUES (:name, 'application/octet-stream', :content) RETURNING id
                """).param("name", filename).param("content", upload.getBytes()).query(Long.class).single();
        return files().stream().filter(file -> file.id() == id).findFirst().orElseThrow();
    }

    @Transactional(readOnly = true)
    public FileData download(long id) {
        return jdbc.sql("SELECT filename, content FROM supervisor_files WHERE id = :id")
                .param("id", id).query((rs, row) -> new FileData(
                        rs.getString("filename"), rs.getBytes("content"))).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Filen finns inte."));
    }

    @Transactional
    public void deleteFile(long id) {
        if (jdbc.sql("DELETE FROM supervisor_files WHERE id = :id").param("id", id).update() == 0) {
            throw new ResponseStatusException(NOT_FOUND, "Filen finns inte.");
        }
    }

    private static void validKey(String key) {
        if (!KEYS.contains(key)) throw new ResponseStatusException(NOT_FOUND, "Sidan finns inte.");
    }

    public record Page(String key, String body) {}
    public record FileInfo(long id, String filename, OffsetDateTime uploadedAt) {}
    public record FileData(String filename, byte[] content) {}
}
