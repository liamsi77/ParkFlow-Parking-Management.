package ma.parking.repository;

import ma.parking.config.JpaUtil;
import ma.parking.model.Vehicule;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;

public class VehiculeRepository {

    public Optional<Vehicule> findById(int id) {
        return JpaUtil.tx(em -> Optional.ofNullable(em.find(Vehicule.class, id)));
    }

    public List<Vehicule> search(String q, Integer idProprietaire, String type) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT v FROM Vehicule v JOIN v.proprietaire u WHERE 1=1");
            Map<String, Object> params = new LinkedHashMap<>();
            if (q != null && !q.isBlank()) {
                jpql.append(" AND (LOWER(v.immatriculation) LIKE :q OR LOWER(v.marque) LIKE :q "
                        + "OR LOWER(v.modele) LIKE :q OR LOWER(u.nom) LIKE :q OR LOWER(u.prenom) LIKE :q)");
                params.put("q", "%" + q.trim().toLowerCase() + "%");
            }
            if (idProprietaire != null) {
                jpql.append(" AND u.id = :uid");
                params.put("uid", idProprietaire);
            }
            if (type != null && !type.isBlank()) {
                jpql.append(" AND v.typeVehicule = :type");
                params.put("type", Vehicule.TypeVehicule.valueOf(type));
            }
            jpql.append(" ORDER BY v.immatriculation");
            var query = em.createQuery(jpql.toString(), Vehicule.class);
            for (Map.Entry<String, Object> e : params.entrySet()) {
                query.setParameter(e.getKey(), e.getValue());
            }
            return query.getResultList();
        });
    }

    public List<Vehicule> findByProprietaire(int idProprietaire) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT v FROM Vehicule v WHERE v.proprietaire.id = :uid ORDER BY v.immatriculation",
                        Vehicule.class)
                .setParameter("uid", idProprietaire)
                .getResultList());
    }

    public boolean immatriculationExists(String immatriculation, Integer excludeId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT COUNT(v) FROM Vehicule v WHERE LOWER(v.immatriculation) = :immat");
            if (excludeId != null) {
                jpql.append(" AND v.id <> :excludeId");
            }
            var query = em.createQuery(jpql.toString(), Long.class)
                    .setParameter("immat", immatriculation.trim().toLowerCase());
            if (excludeId != null) {
                query.setParameter("excludeId", excludeId);
            }
            return query.getSingleResult() > 0;
        });
    }

    public void save(Vehicule v) {
        JpaUtil.run(em -> {
            if (v.getId() == null) {
                em.persist(v);
            } else {
                em.merge(v);
            }
        });
    }

    public void delete(Vehicule v) {
        JpaUtil.run(em -> em.remove(em.contains(v) ? v : em.merge(v)));
    }

    public long countAll() {
        return JpaUtil.tx(em -> em.createQuery("SELECT COUNT(v) FROM Vehicule v", Long.class)
                .getSingleResult());
    }

    /** Le véhicule est-il référencé par des réservations ? */
    public boolean hasReferences(int id) {
        return JpaUtil.tx(em -> {
            Number n = (Number) em.createNativeQuery(
                            "SELECT COUNT(*) FROM reservation WHERE id_vehicule = ?")
                    .setParameter(1, id)
                    .getSingleResult();
            return n.longValue() > 0;
        });
    }
}
