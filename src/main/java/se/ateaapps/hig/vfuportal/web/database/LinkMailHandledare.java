package se.ateaapps.hig.vfuportal.web.database;

/**
 * Datahållare för Registreringslänk till handledare
 * Detta används för att handledare ska kunna logga in i systemet
 */
public class LinkMailHandledare {

    private String regLink;
    private String email;

    public LinkMailHandledare(String regLink, String email) {
        this.regLink = regLink;
        this.email = email;
    }

    public String getRegLink() {
        return regLink;
    }

    public String getEmail() {
        return email;
    }
}
