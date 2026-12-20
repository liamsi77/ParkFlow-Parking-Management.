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

        // prepareAPayer() doit s'exécuter à CHAQUE lecture : le bouton
        // « Nouveau paiement » ouvre la modale côté client (data-open) sans
        // jamais recharger la page en ?action=new, et aucun lien du projet
        // n'pointe vers /paiements?action=new. Sans cet appel systématique la
        // liste des réservations à payer reste vide quoi que dise la base.
        String action = req.getParameter("action");
        prepareList(req, user);
        prepareAPayer(req, user);
        if ("new".equals(action)) {
            req.setAttribute("openModal", "modal-paiement");
            req.setAttribute("formMode", "new");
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
                    Integer id = WebUtil.intOrNull(req.getParameter("id"));
                    if (id == null) {
                        throw new BusinessException("Paiement non précisé.");
                    }
                    service.rembourser(id);
                    WebUtil.flashOk(req, "Paiement remboursé — statut de la réservation recalculé.");
                }
                case "refuser" -> {
                    Integer id = WebUtil.intOrNull(req.getParameter("id"));
                    if (id == null) {
                        throw new BusinessException("Paiement non précisé.");
                    }
                    service.refuser(id);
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
        // Un CLIENT ne consulte que les paiements de ses propres réservations :
        // sans ce filtre la liste renvoyait les paiements de tous les clients.
        req.setAttribute("paiements", service.search(
                WebUtil.trimmed(req.getParameter("q")),
                req.getParameter("statut"),
                req.getParameter("mode"),
                user.isClient() ? user.getId() : null));
        req.setAttribute("q", req.getParameter("q"));
        req.setAttribute("filtreStatut", req.getParameter("statut"));
        req.setAttribute("filtreMode", req.getParameter("mode"));
        if (req.getAttribute("errors") == null) {
            req.setAttribute("errors", Map.of());
        }
    }

    /**
     * Réservations terminées avec un solde restant (liste déroulante de
     * paiement) et, si cette liste est vide, l'explication exacte du motif.
     */
    private void prepareAPayer(HttpServletRequest req, UserSession user) {
        List<Reservation> terminees = reservations.search(null, "TERMINEE", null,
                user.isClient() ? user.getId() : null);
        List<Map<String, Object>> out = new ArrayList<>();
        int sansMontant = 0;
        for (Reservation r : terminees) {
            BigDecimal dejaPaye = service.dejaPaye(r.getId());
            BigDecimal reste = r.getMontantTotal().subtract(dejaPaye);
            if (reste.signum() <= 0) {
                if (r.getMontantTotal().signum() <= 0) {
                    sansMontant++;
                }
                continue;
            }
            out.add(Map.of(
                    "id", r.getId(),
                    "label", "#" + r.getId() + " — " + r.getCodeQr() + " — "
                            + r.getClient().getNomComplet() + " — reste "
                            + reste.toPlainString() + " DH"));
        }
        req.setAttribute("apayer", out);
        req.setAttribute("apayerRaison", raisonListeVide(terminees.size(), sansMontant));
        // Le lien « enregistrer une sortie » n'a de sens que pour le personnel.
        req.setAttribute("apayerSortie", terminees.isEmpty() && !user.isClient());
    }

    /**
     * Explique POURQUOI aucune réservation n'est encaissable. Trois causes
     * réelles et distinctes, plutôt qu'un message unique et faux.
     */
    private String raisonListeVide(int nbTerminees, int sansMontant) {
        if (nbTerminees == 0) {
            return "Aucune réservation n'est encore terminée : le montant n'est "
                    + "calculé qu'au moment de la sortie du véhicule.";
        }
        if (sansMontant == nbTerminees) {
            return "Les " + nbTerminees + " réservation(s) terminée(s) sont "
                    + "gratuites (abonnement actif) : aucun montant à encaisser.";
        }
        return "Les " + nbTerminees + " réservation(s) terminée(s) sont "
                + "entièrement soldées : aucun solde restant à encaisser.";
    }
}
