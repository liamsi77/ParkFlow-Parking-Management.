package ma.parking.repository;

import ma.parking.config.JpaUtil;
import ma.parking.model.Tarif;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class TarifRepository {

    public Optional<Tarif> findById(int id) {
        return JpaUtil.tx(em -> Optional.ofNullable(em.find(Tarif.class, id)));
    }

    public List<Tarif> findAll() {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT t FROM Tarif t JOIN t.parking p ORDER BY p.nom, t.dateDebut DESC", Tarif.class)
                .getResultList());
    }

    public List<Tarif> search(String q, Integer idParking, String statut) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder("SELECT t FROM Tarif t JOIN t.parking p WHERE 1=1");
            if (q != null && !q.isBlank()) {
                jpql.append(" AND (LOWER(t.nomTarif) LIKE :q OR LOWER(p.nom) LIKE :q)");
            }
            if (idParking != null) {
                jpql.append(" AND p.id = :idp");
            }
            if (statut != null && !statut.isBlank()) {
                jpql.append(" AND t.statut = :statut");
            }
            jpql.append(" ORDER BY p.nom, t.dateDebut DESC");
            var query = em.createQuery(jpql.toString(), Tarif.class);
            if (q != null && !q.isBlank()) {
                query.setParameter("q", "%" + q.trim().toLowerCase() + "%");
            }
            if (idParking != null) {
                query.setParameter("idp", idParking);
            }
            if (statut != null && !statut.isBlank()) {
                query.setParameter("statut", Tarif.Statut.valueOf(statut));
            }
            return query.getResultList();
        });
    }

    public List<Tarif> findActifsByParking(int idParking) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT t FROM Tarif t WHERE t.parking.id = :idp AND t.statut = 'ACTIF' "
                                + "ORDER BY t.dateDebut DESC", Tarif.class)
                .setParameter("idp", idParking)
                .getResultList());
    }

    /** Tarif en vigueur dans un parking à une date donnée (le plus récent). */
    public Optional<Tarif> findActifPour(int idParking, LocalDate jour) {
        return JpaUtil.tx(em -> {
            List<Tarif> list = em.createQuery(
                            "SELECT t FROM Tarif t WHERE t.parking.id = :idp AND t.statut = 'ACTIF' "
                                    + "AND t.dateDebut <= :jour AND (t.dateFin IS NULL OR t.dateFin >= :jour) "
                                    + "ORDER BY t.dateDebut DESC", Tarif.class)
                    .setParameter("idp", idParking)
                    .setParameter("jour", jour)
                    .setMaxResults(1)
                    .getResultList();
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        });
    }

    public void save(Tarif t) {
        JpaUtil.run(em -> {
            if (t.getId() == null) {
                em.persist(t);
            } else {
                em.merge(t);
            }
        });
    }

    public void delete(Tarif t) {
        JpaUtil.run(em -> em.remove(em.contains(t) ? t : em.merge(t)));
    }

    /** Le tarif est-il référencé par des réservations ? */
    public boolean hasReferences(int id) {
        return JpaUtil.tx(em -> {
            Number n = (Number) em.createNativeQuery(
                            "SELECT COUNT(*) FROM reservation WHERE id_tarif = ?")
                    .setParameter(1, id)
                    .getSingleResult();
            return n.longValue() > 0;
        });
    }
}
