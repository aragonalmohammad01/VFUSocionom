package se.ateaapps.hig.vfuportal.web.database;
/**
 * Datahållare för Registreringslänk till Samordnare
 * Detta används för att samordnare ska kunna logga in i systemet
 */
public class LinkMailVFUSamordnare {

    private String email;
    private String regLink;

    public LinkMailVFUSamordnare(String email, String link) {
        this.email = email;
        this.regLink = link;
    }

    public String getEmail() {
        return email;
    }

    public String getRegLink() {
        return regLink;
    }
}
