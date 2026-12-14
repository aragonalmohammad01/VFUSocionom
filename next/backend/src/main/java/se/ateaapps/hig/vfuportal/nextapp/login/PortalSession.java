package se.ateaapps.hig.vfuportal.nextapp.login;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

record PortalSession(String email, PortalRole role) {
    private static final String ATTRIBUTE = PortalSession.class.getName();

    static PortalSession current(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (PortalSession) session.getAttribute(ATTRIBUTE);
    }

    void start(HttpServletRequest request) {
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.setAttribute(ATTRIBUTE, this);
    }

    static void end(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
    }
}
