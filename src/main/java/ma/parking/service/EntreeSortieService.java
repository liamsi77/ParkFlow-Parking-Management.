package ma.parking.service;

import ma.parking.config.JpaUtil;
import ma.parking.dto.UserSession;
import ma.parking.exception.BusinessException;
import ma.parking.exception.NotFoundException;
import ma.parking.model.*;
import ma.parking.repository.ReservationRepository;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Entrée / sortie des véhicules :
 * transitions d'état atomiques (réservation + place dans la même transaction)
 * et calcul automatique de la durée et du montant.
 */
public class EntreeSortieService {

    /** Résultat d'une sortie, pour affichage. */
    public record SortieResult(int idReservation, String codeQr, int dureeMinutes,
                               BigDecimal montant, boolean abonnement, BigDecimal dejaPaye) {
        public BigDecimal reste() {
            return montant.subtract(dejaPaye).max(BigDecimal.ZERO);
        }
    }

    private final ReservationRepository repo = new ReservationRepository();

    public List<Reservation> enAttenteEntree(UserSession viewer) {
        return repo.findEnAttenteEntree(viewer != null && viewer.isClient() ? viewer.getId() : null);
    }

    public List<Reservation> enCours(UserSession viewer) {
        return repo.findEnCours(viewer != null && viewer.isClient() ? viewer.getId() : null);
    }

    public Reservation require(int id, UserSession viewer) {
        Reservation r = repo.findById(id).orElseThrow(() ->
                NotFoundException.of("Réservation", id));
        if (viewer != null && viewer.isClient() && r.getClient().getId() != viewer.getId()) {
            throw NotFoundException.of("Réservation", id);
        }
        return r;
    }

    /** Recherche par code QR, immatriculation ou n° de réservation (guichet). */
    public List<Reservation> rechercher(String q, UserSession viewer) {
        if (q == null || q.isBlank()) {
            return List.of();
        }
        Integer viewerId = viewer != null && viewer.isClient() ? viewer.getId() : null;
        return repo.search(q.trim(), null, null, viewerId);
    }

    /** ENTRÉE : horodatage réel, passage EN_COURS, place → OCCUPEE. */
    public Reservation marquerEntree(int id, UserSession viewer) {
        require(id, viewer);
        return JpaUtil.tx(em -> {
            Reservation r = em.find(Reservation.class, id);
            if (r.getEntreeReelle() != null) {
                throw new BusinessException("L'entrée de ce véhicule est déjà enregistrée.");
            }
            if (r.getStatut() != Reservation.Statut.CONFIRMEE
                    && r.getStatut() != Reservation.Statut.EN_ATTENTE) {
                throw new BusinessException("Entrée impossible : statut « "
                        + r.getStatut() + " ».");
            }
            LocalDateTime now = LocalDateTime.now();
            if (now.isAfter(r.getDateFinPrevue().plusDays(1))) {
                throw new BusinessException("Réservation expirée (prévue jusqu'au "
                        + ma.parking.util.Fmt.dt(r.getDateFinPrevue())
                        + "). Annulez-la avant toute nouvelle action.");
            }
            Place place = r.getPlace();
            if (place.getStatut() == Place.Statut.HORS_SERVICE) {
                throw new BusinessException("La place " + place.getNumeroPlace()
                        + " est hors service.");
            }
            if (place.getStatut() == Place.Statut.OCCUPEE) {
                throw new BusinessException("La place " + place.getNumeroPlace()
                        + " est déjà occupée par un autre véhicule.");
            }
            r.setEntreeReelle(now);
            r.setStatut(Reservation.Statut.EN_COURS);
            place.setStatut(Place.Statut.OCCUPEE);
            return r;
        });
    }

    /**
     * SORTIE : durée réelle, montant calculé par {@link PricingService}
     * (gratuit si un abonnement actif couvre le parking ce jour-là),
     * place libérée.
     */
    public SortieResult marquerSortie(int id, UserSession viewer) {
        require(id, viewer);
        return JpaUtil.tx(em -> {
            Reservation r = em.find(Reservation.class, id);
            if (r.getSortieReelle() != null) {
                throw new BusinessException("La sortie de ce véhicule est déjà enregistrée.");
            }
            if (r.getStatut() != Reservation.Statut.EN_COURS) {
                throw new BusinessException("Sortie impossible : le véhicule n'est pas entré.");
            }
            LocalDateTime now = LocalDateTime.now();
            int duree = (int) Math.max(0, Duration.between(r.getEntreeReelle(), now).toMinutes());

            // Règle métier : abonnement actif → stationnement gratuit
            Abonnement abo = em.createQuery(
                            "SELECT a FROM Abonnement a WHERE a.client.id = :uid "
                                    + "AND a.parking.id = :idp AND a.statut = 'ACTIF' "
                                    + "AND a.dateDebut <= :jour AND a.dateFin >= :jour", Abonnement.class)
                    .setParameter("uid", r.getClient().getId())
                    .setParameter("idp", r.getPlace().getParking().getId())
                    .setParameter("jour", r.getEntreeReelle().toLocalDate())
                    .setMaxResults(1)
                    .getResultStream().findFirst().orElse(null);

            BigDecimal montant;
            BigDecimal dejaPaye = em.createQuery(
                            "SELECT COALESCE(SUM(p.montant),0) FROM Paiement p "
                                    + "WHERE p.reservation.id = :rid AND p.statut = 'VALIDE'", BigDecimal.class)
                    .setParameter("rid", r.getId())
                    .getSingleResult();
            if (dejaPaye == null) {
                dejaPaye = BigDecimal.ZERO;
            }

            if (abo != null) {
                montant = BigDecimal.ZERO.setScale(2);
            } else {
                montant = PricingService.calculer(duree, r.getTarif());
            }

            r.setSortieReelle(now);
            r.setDureeMinutes(duree);
            r.setMontantTotal(montant);
            r.setStatut(Reservation.Statut.TERMINEE);

            if (abo != null || dejaPaye.compareTo(montant) >= 0) {
                r.setStatutPaiement(Reservation.StatutPaiement.PAYE);
            } else if (dejaPaye.signum() > 0) {
                r.setStatutPaiement(Reservation.StatutPaiement.PARTIEL);
            } else {
                r.setStatutPaiement(Reservation.StatutPaiement.NON_PAYE);
            }

            Place p = r.getPlace();
            if (p.getStatut() == Place.Statut.OCCUPEE) {
                p.setStatut(Place.Statut.LIBRE);
            }
            return new SortieResult(r.getId(), r.getCodeQr(), duree, montant,
                    abo != null, dejaPaye);
        });
    }
}
