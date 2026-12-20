package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.InscriptionForm;
import ma.parking.exception.ValidationException;
import ma.parking.service.AuthService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Inscription publique : création d'un compte CLIENT.
 *
 * <p>Les comptes ADMIN et EMPLOYE ne passent pas par ici — ils sont créés
 * depuis l'espace d'administration. Après validation, l'utilisateur est
 * renvoyé vers la page de connexion avec un message de succès.</p>
 */
@WebServlet(name = "InscriptionServlet", urlPatterns = {"/inscription"})
public class InscriptionServlet extends HttpServlet {

    private final AuthService auth = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (WebUtil.user(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/dashboard");
            return;
        }
        req.setAttribute("pageTitle", "Créer un compte");
        req.setAttribute("authMode", "register");
        req.setAttribute("next", WebUtil.safeNext(req.getParameter("next")));
        WebUtil.forward("inscription", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (WebUtil.user(req) != null) {
            resp.sendRedirect(req.getContextPath() + "/dashboard");
            return;
        }

        String next = WebUtil.safeNext(req.getParameter("next"));
        InscriptionForm f = InscriptionForm.from(req);

        try {
            auth.register(f);
            String cible = "/login?inscription=ok";
            if (!"/dashboard".equals(next)) {
                cible += "&next=" + URLEncoder.encode(next, StandardCharsets.UTF_8);
            }
            WebUtil.redirect(cible, req, resp);
        } catch (ValidationException e) {
            // On reste sur le formulaire : les erreurs sont affichées champ
            // par champ et les valeurs saisies sont conservées.
            req.setAttribute("pageTitle", "Créer un compte");
            req.setAttribute("authMode", "register");
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("form", f);
            req.setAttribute("next", next);
            WebUtil.forward("inscription", req, resp);
        }
    }
}
