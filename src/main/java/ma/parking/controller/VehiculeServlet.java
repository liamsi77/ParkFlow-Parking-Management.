package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.UserSession;
import ma.parking.dto.VehiculeForm;
import ma.parking.exception.AppException;
import ma.parking.exception.BusinessException;
import ma.parking.exception.ValidationException;
import ma.parking.model.Vehicule;
import ma.parking.service.UtilisateurService;
import ma.parking.service.VehiculeService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.Map;

/** Gestion des véhicules (CRUD). */
@WebServlet(name = "VehiculeServlet", urlPatterns = {"/vehicules"})
public class VehiculeServlet extends HttpServlet {

    private final VehiculeService service = new VehiculeService();
    private final UtilisateurService users = new UtilisateurService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        req.setAttribute("activePage", "vehicules");
        req.setAttribute("pageTitle", "Véhicules");

        String action = req.getParameter("action");
        if ("new".equals(action)) {
            prepareList(req, user);
            req.setAttribute("openModal", "modal-vehicule");
            req.setAttribute("formMode", "new");
        } else if ("edit".equals(action)) {
            Integer id = WebUtil.intOrNull(req.getParameter("id"));
            if (id != null) {
                Vehicule edit = service.require(id);
                if (user.isClient() && (edit.getProprietaire() == null
                        || !Integer.valueOf(user.getId()).equals(edit.getProprietaire().getId()))) {
                    throw new ma.parking.exception.NotFoundException("Véhicule introuvable.");
                }
                req.setAttribute("edit", edit);
            }
            prepareList(req, user);
            req.setAttribute("openModal", "modal-vehicule");
            req.setAttribute("formMode", "edit");
        } else {
            prepareList(req, user);
        }
        WebUtil.forward("vehicules", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        String action = req.getParameter("action");
        VehiculeForm f = VehiculeForm.from(req);

        // Un client ne crée/modifie/supprime que ses propres véhicules
        if (user.isClient() && "create".equals(action)) {
            f.idProprietaire = user.getId();
        }
        if (user.isClient() && "update".equals(action)) {
            Vehicule existing = f.id == null ? null : service.get(f.id).orElse(null);
            if (existing == null || existing.getProprietaire() == null
                    || !Integer.valueOf(user.getId()).equals(existing.getProprietaire().getId())) {
                throw new BusinessException("Action non autorisée.");
            }
            f.idProprietaire = user.getId();
        }
        if (user.isClient() && "delete".equals(action)) {
            Integer id = WebUtil.intOrNull(req.getParameter("id"));
            Vehicule v = id == null ? null : service.get(id).orElse(null);
            if (v == null || v.getProprietaire() == null
                    || !Integer.valueOf(user.getId()).equals(v.getProprietaire().getId())) {
                throw new BusinessException("Action non autorisée.");
            }
        }

        try {
            switch (action == null ? "" : action) {
                case "create" -> {
                    service.create(f);
                    WebUtil.flashOk(req, "Véhicule enregistré.");
                }
                case "update" -> {
                    service.update(f);
                    WebUtil.flashOk(req, "Véhicule mis à jour.");
                }
                case "delete" -> {
                    Integer deleteId = WebUtil.intOrNull(req.getParameter("id"));
                    if (deleteId == null) {
                        throw new BusinessException("Véhicule non précisé.");
                    }
                    service.delete(deleteId);
                    WebUtil.flashOk(req, "Véhicule supprimé.");
                }
                default -> throw new BusinessException("Action inconnue.");
            }
            WebUtil.redirect("vehicules", req, resp);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("openModal", "modal-vehicule");
            req.setAttribute("formMode", "create".equals(action) ? "new" : "edit");
            if (f.id != null) {
                service.get(f.id).ifPresent(v -> req.setAttribute("edit", v));
            }
            prepareList(req, user);
            WebUtil.forward("vehicules", req, resp);
        } catch (AppException e) {
            WebUtil.flashErr(req, e.getUserMessage());
            WebUtil.redirect("vehicules", req, resp);
        }
    }

    private void prepareList(HttpServletRequest req, UserSession user) {
        // UserSession.getId() est un int : sans Integer.valueOf, la branche
        // null de intOrNull serait déboxée et provoquerait un NPE.
        Integer ownerId = user.isClient()
                ? Integer.valueOf(user.getId())
                : WebUtil.intOrNull(req.getParameter("proprietaire"));
        req.setAttribute("vehicules", service.search(
                WebUtil.trimmed(req.getParameter("q")), ownerId,
                req.getParameter("type")));
        req.setAttribute("userList", user.isClient()
                ? java.util.List.of() : users.search(null, null, "ACTIF"));
        req.setAttribute("q", req.getParameter("q"));
        req.setAttribute("filtreType", req.getParameter("type"));
        req.setAttribute("filtreProprietaire", ownerId);
        req.setAttribute("isClient", user.isClient());
        if (req.getAttribute("errors") == null) {
            req.setAttribute("errors", Map.of());
        }
    }
}
