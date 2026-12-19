package ma.parking.repository;

import ma.parking.config.JpaUtil;
import ma.parking.model.Place;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;

public class PlaceRepository {

    public Optional<Place> findById(int id) {
        return JpaUtil.tx(em -> Optional.ofNullable(em.find(Place.class, id)));
    }

    public List<Place> search(String q, Integer idParking, String type, String statut) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT pl FROM Place pl JOIN pl.parking p WHERE 1=1");
            Map<String, Object> params = new LinkedHashMap<>();
            if (q != null && !q.isBlank()) {
                jpql.append(" AND (LOWER(pl.numeroPlace) LIKE :q OR LOWER(p.nom) LIKE :q)");
                params.put("q", "%" + q.trim().toLowerCase() + "%");
            }
            if (idParking != null) {
                jpql.append(" AND p.id = :idp");
                params.put("idp", idParking);
            }
            if (type != null && !type.isBlank()) {
                jpql.append(" AND pl.typePlace = :type");
                params.put("type", Place.TypePlace.valueOf(type));
            }
            if (statut != null && !statut.isBlank()) {
                jpql.append(" AND pl.statut = :statut");
                params.put("statut", Place.Statut.valueOf(statut));
            }
            jpql.append(" ORDER BY p.nom, pl.numeroPlace");
            var query = em.createQuery(jpql.toString(), Place.class);
            for (Map.Entry<String, Object> e : params.entrySet()) {
                query.setParameter(e.getKey(), e.getValue());
            }
            return query.getResultList();
        });
    }

    public List<Place> findByParking(int idParking) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT pl FROM Place pl WHERE pl.parking.id = :idp ORDER BY pl.numeroPlace", Place.class)
                .setParameter("idp", idParking)
                .getResultList());
    }

    /** Places réellement réservables : LIBRE et non hors service. */
    public List<Place> findReservables(int idParking) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT pl FROM Place pl WHERE pl.parking.id = :idp AND pl.statut IN ('LIBRE','RESERVEE') "
                                + "ORDER BY pl.numeroPlace", Place.class)
                .setParameter("idp", idParking)
                .getResultList());
    }

    public void save(Place pl) {
        JpaUtil.run(em -> {
            if (pl.getId() == null) {
                em.persist(pl);
            } else {
                em.merge(pl);
            }
        });
    }

    public void delete(Place pl) {
        JpaUtil.run(em -> em.remove(em.contains(pl) ? pl : em.merge(pl)));
    }

    public long countAll() {
        return JpaUtil.tx(em -> em.createQuery("SELECT COUNT(pl) FROM Place pl", Long.class)
                .getSingleResult());
    }

    public long countByStatut(Place.Statut statut) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(pl) FROM Place pl WHERE pl.statut = :s", Long.class)
                .setParameter("s", statut)
                .getSingleResult());
    }

    public boolean numeroExists(int idParking, String numero, Integer excludeId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT COUNT(pl) FROM Place pl WHERE pl.parking.id = :idp "
                            + "AND LOWER(pl.numeroPlace) = :num");
            if (excludeId != null) {
                jpql.append(" AND pl.id <> :excludeId");
            }
            var query = em.createQuery(jpql.toString(), Long.class)
                    .setParameter("idp", idParking)
                    .setParameter("num", numero.trim().toLowerCase());
            if (excludeId != null) {
                query.setParameter("excludeId", excludeId);
            }
            return query.getSingleResult() > 0;
        });
    }

    public long countByParking(int idParking) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(pl) FROM Place pl WHERE pl.parking.id = :idp", Long.class)
                .setParameter("idp", idParking)
                .getSingleResult());
    }

    /** La place est-elle référencée par des réservations ? */
    public boolean hasReferences(int id) {
        return JpaUtil.tx(em -> {
            Number n = (Number) em.createNativeQuery(
                            "SELECT COUNT(*) FROM reservation WHERE id_place = ?")
                    .setParameter(1, id)
                    .getSingleResult();
            return n.longValue() > 0;
        });
    }
}
