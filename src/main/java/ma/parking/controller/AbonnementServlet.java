package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.AbonnementForm;
import ma.parking.dto.UserSession;
import ma.parking.exception.AppException;
import ma.parking.exception.BusinessException;
import ma.parking.exception.ValidationException;
import ma.parking.model.Abonnement;
import ma.parking.service.AbonnementService;
import ma.parking.service.ParkingService;
import ma.parking.service.UtilisateurService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.Map;

/** Abonnements (CRUD + annulation). */
@WebServlet(name = "AbonnementServlet", urlPatterns = {"/abonnements"})
public class AbonnementServlet extends HttpServlet {

    private final AbonnementService service = new AbonnementService();
    private final UtilisateurService users = new UtilisateurService();
    private final ParkingService parkings = new ParkingService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        req.setAttribute("activePage", "abonnements");
        req.setAttribute("pageTitle", "Abonnements");

        String action = req.getParameter("action");
        if ("new".equals(action)) {
            prepareList(req, user);
            req.setAttribute("openModal", "modal-abonnement");
            req.setAttribute("formMode", "new");
        } else if ("edit".equals(action)) {
            Integer id = WebUtil.intOrNull(req.getParameter("id"));
            if (id != null) {
                Abonnement edit = service.require(id);
                if (user.isClient() && (edit.getClient() == null
                        || !Integer.valueOf(user.getId()).equals(edit.getClient().getId()))) {
                    throw new ma.parking.exception.NotFoundException("Abonnement introuvable.");
                }
                req.setAttribute("edit", edit);
            }
            prepareList(req, user);
            req.setAttribute("openModal", "modal-abonnement");
            req.setAttribute("formMode", "edit");
        } else {
            prepareList(req, user);
        }
        WebUtil.forward("abonnements", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        if (user.isClient()) {
            throw new BusinessException("La gestion des abonnements est réservée au personnel.");
        }
        String action = req.getParameter("action");
        AbonnementForm f = AbonnementForm.from(req);
        try {
            switch (action == null ? "" : action) {
                case "create" -> {
                    service.create(f);
                    WebUtil.flashOk(req, "Abonnement créé.");
                }
                case "update" -> {
                    service.update(f);
                    WebUtil.flashOk(req, "Abonnement mis à jour.");
                }
                case "cancel" -> {
                    Integer cancelId = WebUtil.intOrNull(req.getParameter("id"));
                    if (cancelId == null) {
                        throw new BusinessException("Abonnement non précisé.");
                    }
                    service.cancel(cancelId);
                    WebUtil.flashOk(req, "Abonnement annulé.");
                }
                case "delete" -> {
                    Integer deleteId = WebUtil.intOrNull(req.getParameter("id"));
                    if (deleteId == null) {
                        throw new BusinessException("Abonnement non précisé.");
                    }
                    service.delete(deleteId);
                    WebUtil.flashOk(req, "Abonnement supprimé.");
                }
                default -> throw new BusinessException("Action inconnue.");
            }
            WebUtil.redirect("abonnements", req, resp);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("openModal", "modal-abonnement");
            req.setAttribute("formMode", "create".equals(action) ? "new" : "edit");
            if (f.id != null) {
                service.get(f.id).ifPresent(a -> req.setAttribute("edit", a));
            }
            prepareList(req, user);
            WebUtil.forward("abonnements", req, resp);
        } catch (AppException e) {
            WebUtil.flashErr(req, e.getUserMessage());
            WebUtil.redirect("abonnements", req, resp);
        }
    }

    private void prepareList(HttpServletRequest req, UserSession user) {
        Integer idParking = WebUtil.intOrNull(req.getParameter("parking"));
        req.setAttribute("abonnements", service.search(
                WebUtil.trimmed(req.getParameter("q")),
                req.getParameter("statut"),
                req.getParameter("type"),
                idParking, user));
        req.setAttribute("clientList", user.isClient()
                ? java.util.List.of() : users.search(null, "CLIENT", "ACTIF"));
        req.setAttribute("parkingList", parkings.findAll());
        req.setAttribute("q", req.getParameter("q"));
        req.setAttribute("filtreStatut", req.getParameter("statut"));
        req.setAttribute("filtreType", req.getParameter("type"));
        req.setAttribute("filtreParking", idParking);
        if (req.getAttribute("errors") == null) {
            req.setAttribute("errors", Map.of());
        }
    }
}
