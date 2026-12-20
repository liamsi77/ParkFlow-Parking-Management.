package ma.parking.repository;

import ma.parking.config.JpaUtil;
import ma.parking.model.Paiement;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;

public class PaiementRepository {

    public Optional<Paiement> findById(int id) {
        return JpaUtil.tx(em -> Optional.ofNullable(em.find(Paiement.class, id)));
    }

    public List<Paiement> findByReservation(int idReservation) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT p FROM Paiement p WHERE p.reservation.id = :rid ORDER BY p.datePaiement DESC",
                        Paiement.class)
                .setParameter("rid", idReservation)
                .getResultList());
    }

    /** Somme des paiements validés pour une réservation. */
    public BigDecimal sumValide(int idReservation) {
        BigDecimal sum = JpaUtil.tx(em -> em.createQuery(
                        "SELECT COALESCE(SUM(p.montant), 0) FROM Paiement p "
                                + "WHERE p.reservation.id = :rid AND p.statut = 'VALIDE'", BigDecimal.class)
                .setParameter("rid", idReservation)
                .getSingleResult());
        return sum == null ? BigDecimal.ZERO : sum;
    }

    public List<Paiement> search(String q, String statut, String mode) {
        return search(q, statut, mode, null);
    }

    /**
     * Recherche éventuellement restreinte à un client : un CLIENT ne doit
     * voir que les paiements de ses propres réservations.
     *
     * @param idClient propriétaire à filtrer, ou {@code null} pour tout le monde
     */
    public List<Paiement> search(String q, String statut, String mode, Integer idClient) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT p FROM Paiement p JOIN p.reservation r JOIN r.client c WHERE 1=1");
            Map<String, Object> params = new LinkedHashMap<>();
            if (idClient != null) {
                jpql.append(" AND c.id = :uid");
                params.put("uid", idClient);
            }
            if (q != null && !q.isBlank()) {
                jpql.append(" AND (LOWER(p.referenceTransaction) LIKE :q OR LOWER(r.codeQr) LIKE :q "
                        + "OR LOWER(c.nom) LIKE :q OR LOWER(c.prenom) LIKE :q)");
                params.put("q", "%" + q.trim().toLowerCase() + "%");
            }
            if (statut != null && !statut.isBlank()) {
                jpql.append(" AND p.statut = :statut");
                params.put("statut", Paiement.Statut.valueOf(statut));
            }
            if (mode != null && !mode.isBlank()) {
                jpql.append(" AND p.modePaiement = :mode");
                params.put("mode", Paiement.ModePaiement.valueOf(mode));
            }
            jpql.append(" ORDER BY p.datePaiement DESC");
            var query = em.createQuery(jpql.toString(), Paiement.class);
            for (Map.Entry<String, Object> e : params.entrySet()) {
                query.setParameter(e.getKey(), e.getValue());
            }
            return query.getResultList();
        });
    }

    public void save(Paiement p) {
        JpaUtil.run(em -> {
            if (p.getId() == null) {
                em.persist(p);
            } else {
                em.merge(p);
            }
        });
    }

    public void delete(Paiement p) {
        JpaUtil.run(em -> em.remove(em.contains(p) ? p : em.merge(p)));
    }

    public long countAll() {
        return JpaUtil.tx(em -> em.createQuery("SELECT COUNT(p) FROM Paiement p", Long.class)
                .getSingleResult());
    }
}
