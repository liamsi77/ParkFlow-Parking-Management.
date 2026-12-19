package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.ParkingForm;
import ma.parking.exception.AppException;
import ma.parking.exception.ValidationException;
import ma.parking.model.Parking;
import ma.parking.service.ParkingService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.Map;

/** Gestion des parkings (CRUD). */
@WebServlet(name = "ParkingServlet", urlPatterns = {"/parkings"})
public class ParkingServlet extends HttpServlet {

    private final ParkingService service = new ParkingService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setAttribute("activePage", "parkings");
        req.setAttribute("pageTitle", "Parkings");

        String action = req.getParameter("action");
        if ("new".equals(action)) {
            prepareList(req);
            req.setAttribute("openModal", "modal-parking");
            req.setAttribute("formMode", "new");
        } else if ("edit".equals(action)) {
            Integer id = WebUtil.intOrNull(req.getParameter("id"));
            if (id != null) {
                Parking edit = service.require(id);
                req.setAttribute("edit", edit);
            }
            prepareList(req);
            req.setAttribute("openModal", "modal-parking");
            req.setAttribute("formMode", "edit");
        } else {
            prepareList(req);
        }
        WebUtil.forward("parkings", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String action = req.getParameter("action");
        ParkingForm f = ParkingForm.from(req);
        try {
            switch (action == null ? "" : action) {
                case "create" -> {
                    service.create(f);
                    WebUtil.flashOk(req, "Parking créé avec succès.");
                }
                case "update" -> {
                    service.update(f);
                    WebUtil.flashOk(req, "Parking mis à jour.");
                }
                case "delete" -> {
                    service.delete(Integer.parseInt(req.getParameter("id")));
                    WebUtil.flashOk(req, "Parking supprimé.");
                }
                default -> throw new ma.parking.exception.BusinessException("Action inconnue.");
            }
            WebUtil.redirect("parkings", req, resp);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("openModal", "modal-parking");
            req.setAttribute("formMode", "create".equals(action) ? "new" : "edit");
            if (f.id != null) {
                service.get(f.id).ifPresent(p -> req.setAttribute("edit", p));
            }
            prepareList(req);
            WebUtil.forward("parkings", req, resp);
        } catch (AppException e) {
            WebUtil.flashErr(req, e.getUserMessage());
            WebUtil.redirect("parkings", req, resp);
        }
    }

    private void prepareList(HttpServletRequest req) {
        req.setAttribute("parkings", service.search(
                WebUtil.trimmed(req.getParameter("q")),
                req.getParameter("statut")));
        req.setAttribute("q", req.getParameter("q"));
        req.setAttribute("filtreStatut", req.getParameter("statut"));
        if (req.getAttribute("errors") == null) {
            req.setAttribute("errors", Map.of());
        }
    }
}
