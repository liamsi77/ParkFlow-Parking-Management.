package ma.parking.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.parking.dto.UserSession;

import java.io.IOException;
import java.util.Map;

/** Aides servlet : session, redirections, messages flash, lecture de paramètres. */
public final class WebUtil {

    public static final String SESSION_USER = "user";
    public static final String FLASH_OK = "flashSuccess";
    public static final String FLASH_ERR = "flashError";

    private WebUtil() {
    }

    /** Utilisateur connecté ou {@code null}. */
    public static UserSession user(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        return (UserSession) session.getAttribute(SESSION_USER);
    }

    /** Forward vers /views/&lt;view&gt;.jsp */
    public static void forward(String view, HttpServletRequest req, HttpServletResponse resp)
            throws jakarta.servlet.ServletException, IOException {
        req.getRequestDispatcher("/views/" + view + ".jsp").forward(req, resp);
    }

    /** Redirection vers une servlet (chemin relatif au contexte, ex. "reservations"). */
    public static void redirect(String path, HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        if (path.startsWith("http")) {
            resp.sendRedirect(path);
            return;
        }
        String p = path.startsWith("/") ? path : "/" + path;
        resp.sendRedirect(req.getContextPath() + p);
    }

    public static void flashOk(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute(FLASH_OK, message);
    }

    public static void flashErr(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute(FLASH_ERR, message);
    }

    /** Paramètre entier obligatoire (sinon erreur de validation sur le champ). */
    public static int intParam(HttpServletRequest req, String field, Map<String, String> errors) {
        String raw = req.getParameter(field);
        try {
            return Integer.parseInt(raw);
        } catch (RuntimeException e) {
            errors.put(field, "Valeur obligatoire.");
            return -1;
        }
    }

    public static Integer intOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static String trimmed(String raw) {
        return raw == null ? null : raw.trim();
    }
}
