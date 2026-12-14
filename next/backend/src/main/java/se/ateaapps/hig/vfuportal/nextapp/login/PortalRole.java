package se.ateaapps.hig.vfuportal.nextapp.login;

// Declaration order is the login priority in VFU 3.1.
enum PortalRole {
    ADMIN("admin", "Välkommen admin"),
    STUDENT("student", "Välkommen student"),
    VFU_SAMORDNARE("vfu-samordnare", "Välkommen VFU Samordnare"),
    HANDLEDARE("handledare", "Välkommen handledare");

    private final String slug;
    private final String title;

    PortalRole(String slug, String title) {
        this.slug = slug;
        this.title = title;
    }

    String home() {
        return "/" + slug + "/";
    }

    String title() {
        return title;
    }
}
