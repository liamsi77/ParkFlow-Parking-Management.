package ma.parking.repository;

import ma.parking.config.JpaUtil;
import ma.parking.model.Parking;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ParkingRepository {

    public Optional<Parking> findById(int id) {
        return JpaUtil.tx(em -> Optional.ofNullable(em.find(Parking.class, id)));
    }

    public List<Parking> findAll() {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT p FROM Parking p ORDER BY p.nom", Parking.class)
                .getResultList());
    }

    public List<Parking> search(String q, String statut) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder("SELECT p FROM Parking p WHERE 1=1");
            List<Object> params = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                jpql.append(" AND (LOWER(p.nom) LIKE :q OR LOWER(p.adresse) LIKE :q OR LOWER(p.ville) LIKE :q)");
                params.add("%" + q.trim().toLowerCase() + "%");
            }
            if (statut != null && !statut.isBlank()) {
                jpql.append(" AND p.statut = :statut");
                params.add(Parking.Statut.valueOf(statut));
            }
            jpql.append(" ORDER BY p.nom");
            var query = em.createQuery(jpql.toString(), Parking.class);
            for (int i = 0; i < params.size(); i++) {
                query.setParameter(i + 1, params.get(i));
            }
            return query.getResultList();
        });
    }

    public void save(Parking p) {
        JpaUtil.run(em -> {
            if (p.getId() == null) {
                em.persist(p);
            } else {
                em.merge(p);
            }
        });
    }

    public void delete(Parking p) {
        JpaUtil.run(em -> em.remove(em.contains(p) ? p : em.merge(p)));
    }

    public long countAll() {
        return JpaUtil.tx(em -> em.createQuery("SELECT COUNT(p) FROM Parking p", Long.class)
                .getSingleResult());
    }

    public long countOuverts() {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(p) FROM Parking p WHERE p.statut = 'OUVERT'", Long.class)
                .getSingleResult());
    }

    /** Le parking est-il référencé (places, tarifs, abonnements) ? */
    public boolean hasReferences(int id) {
        return JpaUtil.tx(em -> {
            Number n = (Number) em.createNativeQuery(
                            "SELECT (SELECT COUNT(*) FROM place WHERE id_parking = ?) "
                                    + "+ (SELECT COUNT(*) FROM tarif WHERE id_parking = ?) "
                                    + "+ (SELECT COUNT(*) FROM abonnement WHERE id_parking = ?)")
                    .setParameter(1, id)
                    .setParameter(2, id)
                    .setParameter(3, id)
                    .getSingleResult();
            return n.longValue() > 0;
        });
    }
}
