package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.TarifForm;
import ma.parking.exception.AppException;
import ma.parking.exception.ValidationException;
import ma.parking.model.Tarif;
import ma.parking.service.ParkingService;
import ma.parking.service.TarifService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.Map;

/** Gestion des tarifs (CRUD). */
@WebServlet(name = "TarifServlet", urlPatterns = {"/tarifs"})
public class TarifServlet extends HttpServlet {

    private final TarifService service = new TarifService();
    private final ParkingService parkings = new ParkingService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("activePage", "tarifs");
        req.setAttribute("pageTitle", "Tarifs");

        String action = req.getParameter("action");
        if ("new".equals(action)) {
            prepareList(req);
            req.setAttribute("openModal", "modal-tarif");
            req.setAttribute("formMode", "new");
        } else if ("edit".equals(action)) {
            Integer id = WebUtil.intOrNull(req.getParameter("id"));
            if (id != null) {
                req.setAttribute("edit", service.require(id));
            }
            prepareList(req);
            req.setAttribute("openModal", "modal-tarif");
            req.setAttribute("formMode", "edit");
        } else {
            prepareList(req);
        }
        WebUtil.forward("tarifs", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = req.getParameter("action");
        TarifForm f = TarifForm.from(req);
        try {
            switch (action == null ? "" : action) {
                case "create" -> {
                    service.create(f);
                    WebUtil.flashOk(req, "Tarif créé avec succès.");
                }
                case "update" -> {
                    service.update(f);
                    WebUtil.flashOk(req, "Tarif mis à jour.");
                }
                case "delete" -> {
                    service.delete(Integer.parseInt(req.getParameter("id")));
                    WebUtil.flashOk(req, "Tarif supprimé.");
                }
                default -> throw new ma.parking.exception.BusinessException("Action inconnue.");
            }
            WebUtil.redirect("tarifs", req, resp);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("openModal", "modal-tarif");
            req.setAttribute("formMode", "create".equals(action) ? "new" : "edit");
            if (f.id != null) {
                service.get(f.id).ifPresent(t -> req.setAttribute("edit", t));
            }
            prepareList(req);
            WebUtil.forward("tarifs", req, resp);
        } catch (AppException e) {
            WebUtil.flashErr(req, e.getUserMessage());
            WebUtil.redirect("tarifs", req, resp);
        }
    }

    private void prepareList(HttpServletRequest req) {
        Integer idParking = WebUtil.intOrNull(req.getParameter("parking"));
        req.setAttribute("tarifs", service.search(
                WebUtil.trimmed(req.getParameter("q")), idParking,
                req.getParameter("statut")));
        req.setAttribute("parkingList", parkings.findAll());
        req.setAttribute("q", req.getParameter("q"));
        req.setAttribute("filtreParking", idParking);
        req.setAttribute("filtreStatut", req.getParameter("statut"));
        if (req.getAttribute("errors") == null) {
            req.setAttribute("errors", Map.of());
        }
    }
}
