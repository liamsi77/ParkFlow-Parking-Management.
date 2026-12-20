package ma.parking.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.UserSession;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
/**
 * Authentification + autorisation (rôle) côté serveur.
 * Aucune page protégée n'est accessible sans session valide,
 * et chaque rôle n'accède qu'aux modules autorisés.
 * (déclaré dans web.xml pour garantir l'ordre d'exécution des filtres)
 */
public class SecurityFilter implements Filter {

    /** Rôles autorisés par préfixe de chemin (première règle correspondante gagne). */
    private static final Map<String, Set<UtilisateurRole>> RULES = new LinkedHashMap<>();

    private enum UtilisateurRole { ADMIN, EMPLOYE, CLIENT }

    private static final Set<UtilisateurRole> STAFF = Set.of(UtilisateurRole.ADMIN, UtilisateurRole.EMPLOYE);
    private static final Set<UtilisateurRole> ALL = Set.of(UtilisateurRole.ADMIN, UtilisateurRole.EMPLOYE, UtilisateurRole.CLIENT);

    static {
        RULES.put("/utilisateurs", Set.of(UtilisateurRole.ADMIN));
        RULES.put("/statistiques", STAFF);
        RULES.put("/api/stats", STAFF);
        RULES.put("/parkings", STAFF);
        RULES.put("/places", STAFF);
        RULES.put("/tarifs", STAFF);
        RULES.put("/entree-sortie", ALL);
        RULES.put("/paiements", ALL);
        RULES.put("/abonnements", ALL);
        RULES.put("/vehicules", ALL);
        RULES.put("/reservations", ALL);
        RULES.put("/qr", ALL);
        RULES.put("/dashboard", ALL);
        RULES.put("/logout", ALL);
        // Découverte des parkings : exclusivement l'espace client. Le
        // personnel dispose de la page de gestion /parkings.
        RULES.put("/decouvrir", Set.of(UtilisateurRole.CLIENT));
    }

    /** Chemins accessibles sans connexion. */
    private static boolean isPublic(String path) {
        return path.equals("/login")
                || path.equals("/inscription")
                || path.startsWith("/assets/")
                || path.equals("/favicon.ico")
                || path.equals("/index.jsp");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String path = req.getServletPath();

        if (isPublic(path)) {
            chain.doFilter(request, response);
            return;
        }

        UserSession user = WebUtil.user(req);

        // 1. Authentification
        if (user == null) {
            if (path.startsWith("/api/") || path.startsWith("/qr")) {
                resp.setStatus(401);
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"error\":\"Non authentifié\",\"status\":401}");
                return;
            }
            String next = req.getRequestURI().substring(req.getContextPath().length());
            if (req.getQueryString() != null) {
                next += "?" + req.getQueryString();
            }
            resp.sendRedirect(req.getContextPath() + "/login?next="
                    + java.net.URLEncoder.encode(next, java.nio.charset.StandardCharsets.UTF_8));
            return;
        }

        // 2. Les vues JSP et les fragments ne sont accessibles que par
        //    forward / jsp:include depuis un contrôleur : une requête directe
        //    sur /views/*.jsp ou /fragments/*.jspf contournerait les règles
        //    de rôle ci-dessous et exposerait le gabarit brut.
        //    La garde sur le type de dispatch est explicite : elle n'agit que
        //    sur la requête entrante, jamais sur un forward ni sur l'inclusion
        //    d'un fragment, donc pas de boucle sur /views/error.jsp ni sur
        //    les fragments du layout.
        if (req.getDispatcherType() == DispatcherType.REQUEST
                && (path.startsWith("/views/") || path.startsWith("/fragments/"))) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        // 3. Autorisation par rôle
        Set<UtilisateurRole> allowed = allowedRoles(path);
        if (allowed != null && !allowed.contains(UtilisateurRole.valueOf(user.getRole().name()))) {
            if (path.startsWith("/api/")) {
                resp.setStatus(403);
                resp.setContentType("application/json;charset=UTF-8");
                resp.getWriter().write("{\"error\":\"Accès refusé\",\"status\":403}");
                return;
            }
            resp.setStatus(403);
            req.setAttribute("errorStatus", 403);
            req.setAttribute("errorMessage", "Votre rôle ("
                    + user.getRoleLabel() + ") ne permet pas d'accéder à cette page.");
            req.getRequestDispatcher("/views/error.jsp").forward(req, response);
            return;
        }

        chain.doFilter(request, response);
    }

    private Set<UtilisateurRole> allowedRoles(String path) {
        for (Map.Entry<String, Set<UtilisateurRole>> e : RULES.entrySet()) {
            if (path.startsWith(e.getKey())) {
                return e.getValue();
            }
        }
        return null; // autre chemin (ex. /logout) : simple connexion suffit
    }
}
