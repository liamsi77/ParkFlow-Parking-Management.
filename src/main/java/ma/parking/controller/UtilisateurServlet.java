package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.UserSession;
import ma.parking.dto.UtilisateurForm;
import ma.parking.exception.AppException;
import ma.parking.exception.ValidationException;
import ma.parking.model.Utilisateur;
import ma.parking.service.UtilisateurService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.Map;

/** Gestion des comptes utilisateurs (module ADMIN uniquement). */
@WebServlet(name = "UtilisateurServlet", urlPatterns = {"/utilisateurs"})
public class UtilisateurServlet extends HttpServlet {

    private final UtilisateurService service = new UtilisateurService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        req.setAttribute("activePage", "utilisateurs");
        req.setAttribute("pageTitle", "Utilisateurs");

        String action = req.getParameter("action");
        if ("new".equals(action)) {
            prepareList(req);
            req.setAttribute("openModal", "modal-utilisateur");
            req.setAttribute("formMode", "new");
        } else if ("edit".equals(action)) {
            Integer idParam = WebUtil.intOrNull(req.getParameter("id"));
            int id = idParam == null ? -1 : idParam;
            Utilisateur edit = service.require(id);
            req.setAttribute("edit", edit);
            prepareList(req);
            req.setAttribute("openModal", "modal-utilisateur");
            req.setAttribute("formMode", "edit");
        } else {
            prepareList(req);
        }
        req.setAttribute("currentUserId", user.getId());
        WebUtil.forward("utilisateurs", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        String action = req.getParameter("action");
        UtilisateurForm f = UtilisateurForm.from(req);
        try {
            switch (action == null ? "" : action) {
                case "create" -> {
                    service.create(f);
                    WebUtil.flashOk(req, "Utilisateur créé avec succès.");
                }
                case "update" -> {
                    service.update(f);
                    WebUtil.flashOk(req, "Utilisateur mis à jour.");
                }
                case "delete" -> {
                    Integer deleteId = WebUtil.intOrNull(req.getParameter("id"));
                    if (deleteId == null) {
                        throw new ma.parking.exception.BusinessException("Utilisateur non précisé.");
                    }
                    service.delete(deleteId, user.getId());
                    WebUtil.flashOk(req, "Utilisateur supprimé.");
                }
                default -> throw new ma.parking.exception.BusinessException("Action inconnue.");
            }
            WebUtil.redirect("utilisateurs", req, resp);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("openModal", "modal-utilisateur");
            req.setAttribute("formMode", "create".equals(action) ? "new" : "edit");
            if (f.id != null) {
                service.get(f.id).ifPresent(u -> req.setAttribute("edit", u));
            }
            prepareList(req);
            req.setAttribute("currentUserId", user.getId());
            WebUtil.forward("utilisateurs", req, resp);
        } catch (AppException e) {
            WebUtil.flashErr(req, e.getUserMessage());
            WebUtil.redirect("utilisateurs", req, resp);
        }
    }

    private void prepareList(HttpServletRequest req) {
        req.setAttribute("utilisateurs", service.search(
                WebUtil.trimmed(req.getParameter("q")),
                req.getParameter("role"),
                req.getParameter("statut")));
        req.setAttribute("q", req.getParameter("q"));
        req.setAttribute("filtreRole", req.getParameter("role"));
        req.setAttribute("filtreStatut", req.getParameter("statut"));
        req.setAttribute("errors", req.getAttribute("errors") == null
                ? Map.of() : req.getAttribute("errors"));
    }
}
