package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.PaiementForm;
import ma.parking.dto.UserSession;
import ma.parking.exception.AppException;
import ma.parking.exception.BusinessException;
import ma.parking.exception.ValidationException;
import ma.parking.model.Paiement;
import ma.parking.model.Reservation;
import ma.parking.repository.PaiementRepository;
import ma.parking.repository.ReservationRepository;
import ma.parking.service.PaiementService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Paiements : encaissement, remboursement, refus. */
@WebServlet(name = "PaiementServlet", urlPatterns = {"/paiements"})
public class PaiementServlet extends HttpServlet {

    private final PaiementService service = new PaiementService();
    private final ReservationRepository reservations = new ReservationRepository();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        req.setAttribute("activePage", "paiements");
        req.setAttribute("pageTitle", "Paiements");

        String action = req.getParameter("action");
        if ("new".equals(action)) {
            prepareList(req, user);
            prepareAPayer(req, user);
            req.setAttribute("openModal", "modal-paiement");
            req.setAttribute("formMode", "new");
        } else {
            prepareList(req, user);
        }
        WebUtil.forward("paiements", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        if (user.isClient()) {
            throw new BusinessException("Les opérations de paiement sont réservées au personnel.");
        }
        String action = req.getParameter("action");
        try {
            switch (action == null ? "" : action) {
                case "create" -> {
                    service.create(PaiementForm.from(req));
                    WebUtil.flashOk(req, "Paiement enregistré.");
                }
                case "rembourser" -> {
                    service.rembourser(Integer.parseInt(req.getParameter("id")));
                    WebUtil.flashOk(req, "Paiement remboursé — statut de la réservation recalculé.");
                }
                case "refuser" -> {
                    service.refuser(Integer.parseInt(req.getParameter("id")));
                    WebUtil.flashOk(req, "Paiement refusé.");
                }
                default -> throw new BusinessException("Action inconnue.");
            }
            WebUtil.redirect("paiements", req, resp);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("openModal", "modal-paiement");
            req.setAttribute("formMode", "new");
            prepareList(req, user);
            prepareAPayer(req, user);
            WebUtil.forward("paiements", req, resp);
        } catch (AppException e) {
            WebUtil.flashErr(req, e.getUserMessage());
            WebUtil.redirect("paiements", req, resp);
        }
    }

    private void prepareList(HttpServletRequest req, UserSession user) {
        req.setAttribute("paiements", service.search(
                WebUtil.trimmed(req.getParameter("q")),
                req.getParameter("statut"),
                req.getParameter("mode")));
        req.setAttribute("q", req.getParameter("q"));
        req.setAttribute("filtreStatut", req.getParameter("statut"));
        req.setAttribute("filtreMode", req.getParameter("mode"));
        if (req.getAttribute("errors") == null) {
            req.setAttribute("errors", Map.of());
        }
    }

    /** Réservations terminées avec un solde restant (listes déroulantes de paiement). */
    private void prepareAPayer(HttpServletRequest req, UserSession user) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Reservation r : reservations.search(null, "TERMINEE", null,
                user.isClient() ? user.getId() : null)) {
            BigDecimal dejaPaye = service.dejaPaye(r.getId());
            BigDecimal reste = r.getMontantTotal().subtract(dejaPaye);
            if (reste.signum() <= 0) {
                continue;
            }
            out.add(Map.of(
                    "id", r.getId(),
                    "label", "#" + r.getId() + " — " + r.getCodeQr() + " — "
                            + r.getClient().getNomComplet() + " — reste "
                            + reste.toPlainString() + " DH"));
        }
        req.setAttribute("apayer", out);
    }
}
