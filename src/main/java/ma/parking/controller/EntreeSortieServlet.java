package ma.parking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.UserSession;
import ma.parking.exception.AppException;
import ma.parking.exception.BusinessException;
import ma.parking.model.Reservation;
import ma.parking.service.EntreeSortieService;
import ma.parking.util.Fmt;
import ma.parking.util.WebUtil;

import java.io.IOException;

/** Guichet : entrée / sortie des véhicules (avec calcul automatique durée + prix). */
@WebServlet(name = "EntreeSortieServlet", urlPatterns = {"/entree-sortie"})
public class EntreeSortieServlet extends HttpServlet {

    private final EntreeSortieService service = new EntreeSortieService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        req.setAttribute("activePage", "entree-sortie");
        req.setAttribute("pageTitle", "Entrée / Sortie");

        String q = WebUtil.trimmed(req.getParameter("q"));
        if (q != null && !q.isBlank()) {
            req.setAttribute("resultats", service.rechercher(q, user));
            req.setAttribute("q", q);
        }
        req.setAttribute("enAttente", service.enAttenteEntree(user));
        req.setAttribute("enCours", service.enCours(user));
        WebUtil.forward("entree-sortie", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        if (user.isClient()) {
            throw new BusinessException("L'entrée/sortie est une opération réservée au personnel.");
        }
        String action = req.getParameter("action");
        Integer id = WebUtil.intOrNull(req.getParameter("id"));
        if (id == null) {
            throw new BusinessException("Réservation non précisée.");
        }

        try {
            if ("entree".equals(action)) {
                Reservation r = service.marquerEntree(id, user);
                WebUtil.flashOk(req, "Entrée enregistrée — place "
                        + r.getPlace().getNumeroPlace() + " → occupée.");
            } else if ("sortie".equals(action)) {
                EntreeSortieService.SortieResult res = service.marquerSortie(id, user);
                StringBuilder msg = new StringBuilder("Sortie enregistrée — durée ")
                        .append(Fmt.dur(res.dureeMinutes()))
                        .append(" — montant ").append(Fmt.money(res.montant()));
                if (res.abonnement()) {
                    msg.append(" (abonnement actif : gratuit)");
                } else if (res.reste().signum() > 0) {
                    msg.append(" — reste à payer : ").append(Fmt.money(res.reste()));
                } else {
                    msg.append(" — réglé");
                }
                WebUtil.flashOk(req, msg.toString());
            } else {
                throw new BusinessException("Action inconnue.");
            }
        } catch (AppException e) {
            WebUtil.flashErr(req, e.getUserMessage());
        }
        WebUtil.redirect("entree-sortie", req, resp);
    }
}
