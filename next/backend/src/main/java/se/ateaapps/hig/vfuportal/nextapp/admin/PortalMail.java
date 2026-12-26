package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Properties;

import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@Service
public class PortalMail {
    private final JavaMailSenderImpl sender;
    private final String from;
    private final String publicUrl;
    private final boolean development;

    PortalMail(@Value("${vfu.mail.host:}") String host,
               @Value("${vfu.mail.port:587}") int port,
               @Value("${vfu.mail.user:}") String user,
               @Value("${vfu.mail.password:}") String password,
               @Value("${vfu.mail.from:}") String from,
               @Value("${vfu.public-url:}") String publicUrl,
               @Value("${vfu.dev.accounts:false}") boolean development) {
        this.development = development;
        this.from = from;
        this.publicUrl = publicUrl;
        if (host.isBlank()) {
            this.sender = null;
        } else {
            var mail = new JavaMailSenderImpl();
            mail.setHost(host);
            mail.setPort(port);
            mail.setUsername(user);
            mail.setPassword(password);
            Properties properties = mail.getJavaMailProperties();
            properties.put("mail.smtp.auth", !user.isBlank());
            properties.put("mail.smtp.starttls.enable", "true");
            properties.put("mail.smtp.starttls.required", "true");
            properties.put("mail.smtp.connectiontimeout", "5000");
            properties.put("mail.smtp.timeout", "5000");
            properties.put("mail.smtp.writetimeout", "5000");
            this.sender = mail;
        }
    }

    public boolean studentAdded(String name, String email, String password) {
        return send(email, "Tillgång till VFU-portalen", """
                Hej %s!

                Du kan nu logga in i VFU-portalen.
                E-postadress: %s
                Lösenord: %s

                %s
                """.formatted(name, email, password, publicUrl));
    }

    public boolean matched(String name, String email, String unit) {
        return send(email, "Besked om VFU-plats", """
                Hej %s!

                Du har fått en VFU-plats hos %s. Logga in i VFU-portalen för att se din placering.

                %s
                """.formatted(name, unit, publicUrl));
    }

    public boolean invitation(String name, String email, String role, String link) {
        return send(email, "Registrera konto i VFU-portalen", """
                Hej %s!

                Du har blivit tillagd som %s i VFU-portalen. Öppna länken och välj ditt lösenord:
                %s
                """.formatted(name, role, link));
    }

    public boolean available() {
        return sender != null && !from.isBlank() && !publicUrl.isBlank();
    }

    private boolean send(String to, String subject, String body) {
        if (!available()) {
            if (development) return false;
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                    "E-post är inte konfigurerad. Kontakta systemansvarig.");
        }
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            sender.send(message);
        } catch (MailException exception) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                    "E-post kunde inte skickas. Försök igen.");
        }
        return true;
    }
}
