package ma.parking.service;

import ma.parking.config.JpaUtil;
import ma.parking.dto.ReservationForm;
import ma.parking.dto.UserSession;
import ma.parking.exception.BusinessException;
import ma.parking.exception.NotFoundException;
import ma.parking.model.*;
import ma.parking.repository.PaiementRepository;
import ma.parking.repository.ReservationRepository;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Réservations : création atomique avec validation complète
 * (cohérence place/tarif/parking, chevauchements, transitions de statut).
 */
public class ReservationService {

    private final ReservationRepository repo = new ReservationRepository();
    private final PaiementRepository paiements = new PaiementRepository();

    public List<Reservation> search(String q, String statut, Integer idParking, UserSession viewer) {
        Integer viewerId = viewer != null && viewer.isClient() ? viewer.getId() : null;
        return repo.search(q, statut, idParking, viewerId);
    }

    public Optional<Reservation> get(int id) {
        return repo.findById(id);
    }

    /** Réservation visible par le connecté (un client ne voit que les siennes). */
    public Reservation require(int id, UserSession viewer) {
        Reservation r = repo.findById(id).orElseThrow(() ->
                NotFoundException.of("Réservation", id));
        if (viewer != null && viewer.isClient()
                && r.getClient().getId() != viewer.getId()) {
            throw NotFoundException.of("Réservation", id);
        }
        return r;
    }

    /** Création : tout est validé ET persisté dans UNE transaction. */
    public void create(ReservationForm f, UserSession actor) {
        f.check(); // erreurs de format déjà collectées par le parse
        JpaUtil.tx(em -> {
            Utilisateur client = f.idClient == null ? null : em.find(Utilisateur.class, f.idClient);
            Vehicule vehicule = f.idVehicule == null ? null : em.find(Vehicule.class, f.idVehicule);
            Place place = f.idPlace == null ? null : em.find(Place.class, f.idPlace);
            Tarif tarif = f.idTarif == null ? null : em.find(Tarif.class, f.idTarif);

            if (client == null) f.error("id_utilisateur", "Client introuvable.");
            if (vehicule == null) f.error("id_vehicule", "Véhicule introuvable.");
            if (place == null) f.error("id_place", "Place introuvable.");
            if (tarif == null) f.error("id_tarif", "Tarif introuvable.");
            if (actor != null && actor.isClient()
                    && (vehicule == null || vehicule.getProprietaire().getId() != actor.getId())) {
                f.error("id_vehicule", "Vous ne pouvez réserver que vos propres véhicules.");
            }
            f.check();

            validerCohérence(f, em, place, tarif, null);

            Reservation r = new Reservation();
            r.setClient(client);
            r.setVehicule(vehicule);
            r.setPlace(place);
            r.setTarif(tarif);
            r.setDateReservation(LocalDateTime.now());
            r.setDateDebutPrevue(f.dateDebut);
            r.setDateFinPrevue(f.dateFin);
            r.setStatut(Reservation.Statut.CONFIRMEE);
            r.setStatutPaiement(Reservation.StatutPaiement.NON_PAYE);
            r.setMontantTotal(java.math.BigDecimal.ZERO);
            r.setDureeMinutes(0);
            r.setCodeQr(genererCodeQr(em));
            em.persist(r);

            if (place.getStatut() == Place.Statut.LIBRE) {
                place.setStatut(Place.Statut.RESERVEE);
            }
            return null;
        });
    }

    /** Modification d'une réservation non démarrée. */
    public void update(ReservationForm f, UserSession actor) {
        f.check();
        JpaUtil.tx(em -> {
            Reservation r = em.find(Reservation.class, f.id);
            if (r == null) {
                throw NotFoundException.of("Réservation", f.id);
            }
            if (r.isEntreeEffectuee()) {
                throw new BusinessException("Impossible de modifier une réservation "
                        + "dont l'entrée est déjà enregistrée.");
            }
            if (r.getStatut() == Reservation.Statut.TERMINEE
                    || r.getStatut() == Reservation.Statut.ANNULEE) {
                throw new BusinessException("Cette réservation est déjà " + libelle(r) + ".");
            }

            Utilisateur client = f.idClient == null ? null : em.find(Utilisateur.class, f.idClient);
            Vehicule vehicule = f.idVehicule == null ? null : em.find(Vehicule.class, f.idVehicule);
            Place place = f.idPlace == null ? null : em.find(Place.class, f.idPlace);
            Tarif tarif = f.idTarif == null ? null : em.find(Tarif.class, f.idTarif);

            if (client == null) f.error("id_utilisateur", "Client introuvable.");
            if (vehicule == null) f.error("id_vehicule", "Véhicule introuvable.");
            if (place == null) f.error("id_place", "Place introuvable.");
            if (tarif == null) f.error("id_tarif", "Tarif introuvable.");
            f.check();

            validerCohérence(f, em, place, tarif, r.getId());

            Place anciennePlace = r.getPlace();
            if (!anciennePlace.getId().equals(place.getId())
                    && anciennePlace.getStatut() == Place.Statut.RESERVEE) {
                anciennePlace.setStatut(Place.Statut.LIBRE);
            }
            if (place.getStatut() == Place.Statut.LIBRE) {
                place.setStatut(Place.Statut.RESERVEE);
            }

            r.setClient(client);
            r.setVehicule(vehicule);
            r.setPlace(place);
            r.setTarif(tarif);
            r.setDateDebutPrevue(f.dateDebut);
            r.setDateFinPrevue(f.dateFin);
            return null;
        });
    }

    /** Annulation (libère la place si elle était réservée par cette réservation). */
    public void cancel(int id, UserSession actor) {
        Reservation r = require(id, actor);
        if (r.isEntreeEffectuee()) {
            throw new BusinessException("Le véhicule est déjà entré : "
                    + "procédez à la sortie avant toute annulation.");
        }
        if (r.getStatut() == Reservation.Statut.TERMINEE
                || r.getStatut() == Reservation.Statut.ANNULEE) {
            throw new BusinessException("Cette réservation est déjà " + libelle(r) + ".");
        }
        if (paiements.sumValide(r.getId()).signum() > 0) {
            throw new BusinessException("Annulation impossible : des paiements sont enregistrés. "
                    + "Remboursez-les d'abord depuis la page Paiements.");
        }

        JpaUtil.run(em -> {
            Reservation managed = em.find(Reservation.class, id);
            managed.setStatut(Reservation.Statut.ANNULEE);
            Place p = managed.getPlace();
            if (p.getStatut() == Place.Statut.RESERVEE) {
                p.setStatut(Place.Statut.LIBRE);
            }
        });
    }

    public void confirm(int id, UserSession actor) {
        Reservation r = require(id, actor);
        if (r.getStatut() != Reservation.Statut.EN_ATTENTE) {
            throw new BusinessException("Seule une réservation en attente peut être confirmée.");
        }
        JpaUtil.run(em -> {
            Reservation managed = em.find(Reservation.class, id);
            managed.setStatut(Reservation.Statut.CONFIRMEE);
            Place p = managed.getPlace();
            if (p.getStatut() == Place.Statut.LIBRE) {
                p.setStatut(Place.Statut.RESERVEE);
            }
        });
    }

    /** Suppression : uniquement une annulation sans aucun paiement. */
    public void delete(int id, UserSession actor) {
        Reservation r = require(id, actor);
        if (r.getStatut() != Reservation.Statut.ANNULEE) {
            throw new BusinessException("Seule une réservation annulée peut être supprimée.");
        }
        if (paiements.sumValide(r.getId()).signum() > 0
                || !paiements.findByReservation(id).isEmpty()) {
            throw new BusinessException("Des paiements existent : suppression impossible "
                    + "(conservez l'historique).");
        }
        repo.delete(r);
    }

    // ------------------------------------------------------------------ règles

    /** Cohérence place ↔ tarif ↔ parking + chevauchements + état de la place. */
    private void validerCohérence(ReservationForm f, jakarta.persistence.EntityManager em,
                                  Place place, Tarif tarif, Integer excludeId) {
        if (place != null && tarif != null
                && !place.getParking().getId().equals(tarif.getParking().getId())) {
            f.error("id_tarif", "Ce tarif n'appartient pas au parking de la place sélectionnée ("
                    + place.getParking().getNom() + ").");
        }
        if (place != null) {
            if (place.getStatut() == Place.Statut.HORS_SERVICE) {
                f.error("id_place", "Cette place est hors service.");
            } else if (place.getStatut() == Place.Statut.OCCUPEE) {
                f.error("id_place", "Cette place est actuellement occupée.");
            }
        }
        f.check();

        // Règle métier clé : aucun chevauchement sur une même place
        StringBuilder jpql = new StringBuilder(
                "SELECT COUNT(r) FROM Reservation r WHERE r.place.id = :place "
                        + "AND r.statut IN ('EN_ATTENTE','CONFIRMEE','EN_COURS') "
                        + "AND r.dateDebutPrevue < :fin AND r.dateFinPrevue > :debut");
        if (excludeId != null) {
            jpql.append(" AND r.id <> :excludeId");
        }
        var q = em.createQuery(jpql.toString(), Long.class)
                .setParameter("place", place.getId())
                .setParameter("debut", f.dateDebut)
                .setParameter("fin", f.dateFin);
        if (excludeId != null) {
            q.setParameter("excludeId", excludeId);
        }
        if (q.getSingleResult() > 0) {
            f.error("date_debut", "Chevauchement : cette place est déjà réservée sur ce créneau.");
        }
        f.check();
    }

    private String genererCodeQr(jakarta.persistence.EntityManager em) {
        for (int i = 0; i < 6; i++) {
            String code = "QR-" + UUID.randomUUID().toString().replace("-", "")
                    .substring(0, 10).toUpperCase();
            Long count = em.createQuery(
                            "SELECT COUNT(r) FROM Reservation r WHERE r.codeQr = :c", Long.class)
                    .setParameter("c", code)
                    .getSingleResult();
            if (count == 0) {
                return code;
            }
        }
        throw new BusinessException("Impossible de générer un code QR unique.");
    }

    private static String libelle(Reservation r) {
        return switch (r.getStatut()) {
            case TERMINEE -> "terminée";
            case ANNULEE -> "annulée";
            default -> "traitée";
        };
    }

    /** Durée prévue en minutes (affichage / estimation). */
    public static int dureePrevueMinutes(Reservation r) {
        if (r.getDateDebutPrevue() == null || r.getDateFinPrevue() == null) {
            return 0;
        }
        return (int) Math.max(0, Duration.between(r.getDateDebutPrevue(), r.getDateFinPrevue()).toMinutes());
    }
}
