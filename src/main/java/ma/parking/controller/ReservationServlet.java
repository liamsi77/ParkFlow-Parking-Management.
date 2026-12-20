package ma.parking.controller;

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.parking.dto.ReservationForm;
import ma.parking.dto.UserSession;
import ma.parking.exception.AppException;
import ma.parking.exception.BusinessException;
import ma.parking.exception.ValidationException;
import ma.parking.model.Reservation;
import ma.parking.repository.PaiementRepository;
import ma.parking.repository.PlaceRepository;
import ma.parking.repository.TarifRepository;
import ma.parking.repository.VehiculeRepository;
import ma.parking.service.ParkingService;
import ma.parking.service.PricingService;
import ma.parking.service.ReservationService;
import ma.parking.service.UtilisateurService;
import ma.parking.util.WebUtil;

import java.io.IOException;
import java.util.*;

/** Réservations : recherche, création avec cascade place/tarif, annulation, suppression. */
@WebServlet(name = "ReservationServlet", urlPatterns = {"/reservations"})
public class ReservationServlet extends HttpServlet {

    private final ReservationService service = new ReservationService();
    private final UtilisateurService users = new UtilisateurService();
    private final ParkingService parkings = new ParkingService();
    private final PlaceRepository places = new PlaceRepository();
    private final TarifRepository tarifs = new TarifRepository();
    private final VehiculeRepository vehicules = new VehiculeRepository();
    private final PaiementRepository paiements = new PaiementRepository();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        req.setAttribute("activePage", "reservations");
        req.setAttribute("pageTitle", "Réservations");

        String action = req.getParameter("action");
        if ("detail".equals(action)) {
            Integer id = WebUtil.intOrNull(req.getParameter("id"));
            if (id != null) {
                Reservation r = service.require(id, user);
                req.setAttribute("reservation", r);
                req.setAttribute("paiements", paiements.findByReservation(r.getId()));
                req.setAttribute("dejaPaye", paiements.sumValide(r.getId()));
                if (!r.isEntreeEffectuee()) {
                    req.setAttribute("estimation",
                            PricingService.estimer(r.getDateDebutPrevue(), r.getDateFinPrevue(), r.getTarif()));
                }
            }
            prepareList(req, user);
            req.setAttribute("openModal", "modal-detail");
        } else if ("new".equals(action)) {
            prepareList(req, user);
            prepareFormRefs(req, user);
            req.setAttribute("openModal", "modal-reservation");
            req.setAttribute("formMode", "new");
        } else if ("edit".equals(action)) {
            Integer id = WebUtil.intOrNull(req.getParameter("id"));
            if (id != null) {
                Reservation edit = service.require(id, user);
                if (edit.isEntreeEffectuee()) {
                    throw new BusinessException("Entrée déjà enregistrée : modification impossible.");
                }
                req.setAttribute("edit", edit);
            }
            prepareList(req, user);
            prepareFormRefs(req, user);
            req.setAttribute("openModal", "modal-reservation");
            req.setAttribute("formMode", "edit");
        } else {
            prepareList(req, user);
        }
        WebUtil.forward("reservations", req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        UserSession user = WebUtil.user(req);
        String action = req.getParameter("action");
        ReservationForm f = ReservationForm.from(req);

        // Un client ne réserve que pour lui-même
        if (user.isClient() && ("create".equals(action) || "update".equals(action))) {
            f.idClient = user.getId();
        }

        try {
            switch (action == null ? "" : action) {
                case "create" -> {
                    service.create(f, user);
                    WebUtil.flashOk(req, "Réservation créée — code QR généré.");
                }
                case "update" -> {
                    service.update(f, user);
                    WebUtil.flashOk(req, "Réservation mise à jour.");
                }
                case "confirm" -> {
                    Integer id = WebUtil.intOrNull(req.getParameter("id"));
                    if (id == null) {
                        throw new BusinessException("Réservation non précisée.");
                    }
                    service.confirm(id, user);
                    WebUtil.flashOk(req, "Réservation confirmée.");
                }
                case "cancel" -> {
                    Integer id = WebUtil.intOrNull(req.getParameter("id"));
                    if (id == null) {
                        throw new BusinessException("Réservation non précisée.");
                    }
                    service.cancel(id, user);
                    WebUtil.flashOk(req, "Réservation annulée — place libérée.");
                }
                case "delete" -> {
                    Integer id = WebUtil.intOrNull(req.getParameter("id"));
                    if (id == null) {
                        throw new BusinessException("Réservation non précisée.");
                    }
                    service.delete(id, user);
                    WebUtil.flashOk(req, "Réservation supprimée.");
                }
                default -> throw new BusinessException("Action inconnue.");
            }
            WebUtil.redirect("reservations", req, resp);
        } catch (ValidationException e) {
            req.setAttribute("errors", e.getErrors());
            req.setAttribute("openModal", "modal-reservation");
            req.setAttribute("formMode", "create".equals(action) ? "new" : "edit");
            if (f.id != null) {
                service.get(f.id).ifPresent(r -> req.setAttribute("edit", r));
            }
            prepareList(req, user);
            prepareFormRefs(req, user);
            WebUtil.forward("reservations", req, resp);
        } catch (AppException e) {
            WebUtil.flashErr(req, e.getUserMessage());
            WebUtil.redirect("reservations", req, resp);
        }
    }

    private void prepareList(HttpServletRequest req, UserSession user) {
        Integer idParking = WebUtil.intOrNull(req.getParameter("parking"));
        req.setAttribute("reservations", service.search(
                WebUtil.trimmed(req.getParameter("q")),
                req.getParameter("statut"), idParking, user));
        req.setAttribute("parkingList", parkings.findAll());
        req.setAttribute("q", req.getParameter("q"));
        req.setAttribute("filtreStatut", req.getParameter("statut"));
        req.setAttribute("filtreParking", idParking);
        if (req.getAttribute("errors") == null) {
            req.setAttribute("errors", Map.of());
        }
    }

    /** Données de formulaire + JSON de cascade (véhicules/places/tarifs par parking). */
    private void prepareFormRefs(HttpServletRequest req, UserSession user) {
        req.setAttribute("clientList", user.isClient()
                ? List.of() : users.search(null, null, "ACTIF"));
        req.setAttribute("vehiculeList", user.isClient()
                ? vehicules.findByProprietaire(user.getId()) : vehicules.search(null, null, null));
        req.setAttribute("parkingList", parkings.findAll());

        List<Map<String, Object>> vehiculesJson = new ArrayList<>();
        for (var v : (user.isClient()
                ? vehicules.findByProprietaire(user.getId()) : vehicules.search(null, null, null))) {
            Map<String, Object> e = new HashMap<>();
            e.put("id", v.getId());
            e.put("immat", v.getImmatriculation());
            e.put("clientId", v.getProprietaire().getId());
            vehiculesJson.add(e);
        }
        List<Map<String, Object>> placesJson = new ArrayList<>();
        for (var p : places.search(null, null, null, null)) {
            Map<String, Object> e = new HashMap<>();
            e.put("id", p.getId());
            e.put("numero", p.getNumeroPlace());
            e.put("parkingId", p.getParking().getId());
            e.put("statut", p.getStatut().name());
            e.put("type", p.getTypePlace().name());
            placesJson.add(e);
        }
        List<Map<String, Object>> tarifsJson = new ArrayList<>();
        for (var t : tarifs.findAll()) {
            Map<String, Object> e = new HashMap<>();
            e.put("id", t.getId());
            e.put("nom", t.getNomTarif());
            e.put("parkingId", t.getParking().getId());
            e.put("prixHeure", t.getPrixHeure());
            tarifsJson.add(e);
        }
        Map<String, Object> blob = new HashMap<>();
        blob.put("vehicules", vehiculesJson);
        blob.put("places", placesJson);
        blob.put("tarifs", tarifsJson);
        req.setAttribute("formJson", gson.toJson(blob));
    }
}
