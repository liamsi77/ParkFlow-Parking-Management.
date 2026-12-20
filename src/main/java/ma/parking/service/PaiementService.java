package ma.parking.service;

import ma.parking.config.JpaUtil;
import ma.parking.dto.PaiementForm;
import ma.parking.exception.BusinessException;
import ma.parking.exception.NotFoundException;
import ma.parking.model.Paiement;
import ma.parking.model.Reservation;
import ma.parking.repository.PaiementRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Paiements : encaissement, remboursement et recalcul automatique du statut. */
public class PaiementService {

    private final PaiementRepository repo = new PaiementRepository();

    public List<Paiement> search(String q, String statut, String mode) {
        return search(q, statut, mode, null);
    }

    /**
     * Recherche des paiements, éventuellement limitée à un client :
     * un CLIENT ne consulte que les paiements de ses réservations.
     *
     * @param idClient propriétaire à filtrer, ou {@code null} pour tout le monde
     */
    public List<Paiement> search(String q, String statut, String mode, Integer idClient) {
        return repo.search(q, statut, mode, idClient);
    }

    public List<Paiement> findByReservation(int idReservation) {
        return repo.findByReservation(idReservation);
    }

    public Optional<Paiement> get(int id) {
        return repo.findById(id);
    }

    public BigDecimal dejaPaye(int idReservation) {
        return repo.sumValide(idReservation);
    }

    /**
     * Encaissement atomique : contrôle du solde restant + mise à jour du statut
     * de paiement de la réservation dans la même transaction.
     */
    public void create(PaiementForm f) {
        f.check();
        JpaUtil.run(em -> {
            Reservation r = em.find(Reservation.class, f.idReservation);
            if (r == null) {
                throw NotFoundException.of("Réservation", f.idReservation);
            }
            if (r.getStatut() == Reservation.Statut.ANNULEE) {
                throw new BusinessException("Réservation annulée : paiement impossible.");
            }
            if (r.getStatut() != Reservation.Statut.TERMINEE) {
                throw new BusinessException("Le montant n'est pas encore calculé "
                        + "(sortie non effectuée) : encaissement impossible.");
            }

            BigDecimal dejaPaye = sommeValide(em, r.getId());
            BigDecimal reste = r.getMontantTotal().subtract(dejaPaye).max(BigDecimal.ZERO);
            if (f.montant.compareTo(reste) > 0) {
                f.error("montant", "Le montant dépasse le solde restant ("
                        + reste.toPlainString() + ").");
            }
            f.check();

            Paiement p = new Paiement(r, f.montant, Paiement.ModePaiement.valueOf(f.modePaiement));
            em.persist(p);

            BigDecimal nouvelleSomme = dejaPaye.add(f.montant);
            r.setStatutPaiement(nouvelleSomme.compareTo(r.getMontantTotal()) >= 0
                    ? Reservation.StatutPaiement.PAYE
                    : Reservation.StatutPaiement.PARTIEL);
        });
    }

    /** Remboursement : le statut de la réservation est recalculé automatiquement. */
    public void rembourser(int id) {
        JpaUtil.run(em -> {
            Paiement p = em.find(Paiement.class, id);
            if (p == null) {
                throw NotFoundException.of("Paiement", id);
            }
            if (p.getStatut() != Paiement.Statut.VALIDE) {
                throw new BusinessException("Seul un paiement validé peut être remboursé.");
            }
            p.setStatut(Paiement.Statut.REMBOURSE);
            recalculerStatut(em, p.getReservation());
        });
    }

    /** Refus d'un paiement (cas des tentatives en attente). */
    public void refuser(int id) {
        JpaUtil.run(em -> {
            Paiement p = em.find(Paiement.class, id);
            if (p == null) {
                throw NotFoundException.of("Paiement", id);
            }
            if (p.getStatut() == Paiement.Statut.REMBOURSE) {
                throw new BusinessException("Un paiement remboursé ne peut pas être refusé.");
            }
            p.setStatut(Paiement.Statut.REFUSE);
            recalculerStatut(em, p.getReservation());
        });
    }

    private BigDecimal sommeValide(jakarta.persistence.EntityManager em, int idReservation) {
        BigDecimal sum = em.createQuery(
                        "SELECT COALESCE(SUM(p.montant),0) FROM Paiement p "
                                + "WHERE p.reservation.id = :rid AND p.statut = 'VALIDE'", BigDecimal.class)
                .setParameter("rid", idReservation)
                .getSingleResult();
        return sum == null ? BigDecimal.ZERO : sum;
    }

    private void recalculerStatut(jakarta.persistence.EntityManager em, Reservation r) {
        BigDecimal valide = sommeValide(em, r.getId());
        if (valide.compareTo(r.getMontantTotal()) >= 0 && r.getMontantTotal().signum() > 0) {
            r.setStatutPaiement(Reservation.StatutPaiement.PAYE);
        } else if (valide.signum() > 0) {
            r.setStatutPaiement(Reservation.StatutPaiement.PARTIEL);
        } else {
            Long rembourses = em.createQuery(
                            "SELECT COUNT(p) FROM Paiement p WHERE p.reservation.id = :rid "
                                    + "AND p.statut = 'REMBOURSE'", Long.class)
                    .setParameter("rid", r.getId())
                    .getSingleResult();
            r.setStatutPaiement(rembourses > 0
                    ? Reservation.StatutPaiement.REMBOURSE
                    : Reservation.StatutPaiement.NON_PAYE);
        }
    }
}
