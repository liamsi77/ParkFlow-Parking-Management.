package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.parking.dto.UserSession;
import ma.parking.exception.BusinessException;
import ma.parking.service.AuthService;
import ma.parking.util.WebUtil;

import java.io.IOException;

/** Connexion / déconnexion. */
@WebServlet(name = "AuthServlet", urlPatterns = {"/login", "/logout"})
public class AuthServlet extends HttpServlet {

    private final AuthService auth = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = req.getServletPath();
        if ("/logout".equals(path)) {
            HttpSession session = req.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (WebUtil.user(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/dashboard");
            return;
        }
        req.setAttribute("pageTitle", "Connexion");
        // Pré-remplissage des démos si ?demo=admin|employe|client
        String demo = req.getParameter("demo");
        if (demo != null) {
            switch (demo) {
                case "admin" -> req.setAttribute("demoEmail", "anas@gmail.com");
                case "employe" -> req.setAttribute("demoEmail", "ismail@gmail.com");
                default -> req.setAttribute("demoEmail", "imad@gmail.com");
            }
        }
        WebUtil.forward("login", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String email = WebUtil.trimmed(req.getParameter("email"));
        String motDePasse = req.getParameter("mot_de_passe");
        String next = req.getParameter("next");

        try {
            UserSession user = auth.login(email, motDePasse);
            // Nouvelle session (protection contre le détournement de session)
            HttpSession ancienne = req.getSession(false);
            if (ancienne != null) {
                ancienne.invalidate();
            }
            HttpSession session = req.getSession(true);
            session.setAttribute(WebUtil.SESSION_USER, user);
            session.setMaxInactiveInterval(30 * 60);

            String cible = (next != null && !next.isBlank() && next.startsWith("/")
                    && !next.startsWith("//"))
                    ? next : "/dashboard";
            resp.sendRedirect(req.getContextPath() + cible);
        } catch (BusinessException e) {
            req.setAttribute("pageTitle", "Connexion");
            req.setAttribute("error", e.getMessage());
            req.setAttribute("email", email);
            req.setAttribute("next", next);
            WebUtil.forward("login", req, resp);
        }
    }
}
