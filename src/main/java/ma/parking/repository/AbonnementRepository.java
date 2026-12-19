package ma.parking.repository;

import ma.parking.config.JpaUtil;
import ma.parking.model.Abonnement;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;

public class AbonnementRepository {

    public Optional<Abonnement> findById(int id) {
        return JpaUtil.tx(em -> Optional.ofNullable(em.find(Abonnement.class, id)));
    }

    public List<Abonnement> search(String q, String statut, String type, Integer idParking, Integer viewerId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT a FROM Abonnement a JOIN a.client c JOIN a.parking p WHERE 1=1");
            Map<String, Object> params = new LinkedHashMap<>();
            if (q != null && !q.isBlank()) {
                jpql.append(" AND (LOWER(c.nom) LIKE :q OR LOWER(c.prenom) LIKE :q OR LOWER(c.email) LIKE :q "
                        + "OR LOWER(p.nom) LIKE :q)");
                params.put("q", "%" + q.trim().toLowerCase() + "%");
            }
            if (statut != null && !statut.isBlank()) {
                jpql.append(" AND a.statut = :statut");
                params.put("statut", Abonnement.Statut.valueOf(statut));
            }
            if (type != null && !type.isBlank()) {
                jpql.append(" AND a.typeAbonnement = :type");
                params.put("type", Abonnement.TypeAbonnement.valueOf(type));
            }
            if (idParking != null) {
                jpql.append(" AND p.id = :idp");
                params.put("idp", idParking);
            }
            if (viewerId != null) {
                jpql.append(" AND c.id = :uid");
                params.put("uid", viewerId);
            }
            jpql.append(" ORDER BY a.dateDebut DESC");
            var query = em.createQuery(jpql.toString(), Abonnement.class);
            for (Map.Entry<String, Object> e : params.entrySet()) {
                query.setParameter(e.getKey(), e.getValue());
            }
            return query.getResultList();
        });
    }

    /** Abonnement actif couvrant une date pour un client sur un parking. */
    public Optional<Abonnement> findActifPour(int idClient, int idParking, LocalDate jour) {
        return JpaUtil.tx(em -> {
            List<Abonnement> list = em.createQuery(
                            "SELECT a FROM Abonnement a WHERE a.client.id = :uid AND a.parking.id = :idp "
                                    + "AND a.statut = 'ACTIF' AND a.dateDebut <= :jour AND a.dateFin >= :jour "
                                    + "ORDER BY a.dateFin DESC", Abonnement.class)
                    .setParameter("uid", idClient)
                    .setParameter("idp", idParking)
                    .setParameter("jour", jour)
                    .setMaxResults(1)
                    .getResultList();
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        });
    }

    /** Règle métier : pas deux abonnements actifs qui se chevauchent sur le même couple client/parking. */
    public boolean existeChevauchement(int idClient, int idParking, LocalDate debut, LocalDate fin,
                                       Integer excludeId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT COUNT(a) FROM Abonnement a WHERE a.client.id = :uid AND a.parking.id = :idp "
                            + "AND a.statut = 'ACTIF' AND a.dateDebut <= :fin AND a.dateFin >= :debut");
            if (excludeId != null) {
                jpql.append(" AND a.id <> :excludeId");
            }
            var query = em.createQuery(jpql.toString(), Long.class)
                    .setParameter("uid", idClient)
                    .setParameter("idp", idParking)
                    .setParameter("debut", debut)
                    .setParameter("fin", fin);
            if (excludeId != null) {
                query.setParameter("excludeId", excludeId);
            }
            return query.getSingleResult() > 0;
        });
    }

    /** Passe de maintenance : passe en EXPIRE les abonnements actifs échus. */
    public int expirerEchus() {
        return JpaUtil.tx(em -> em.createQuery(
                        "UPDATE Abonnement a SET a.statut = 'EXPIRE' "
                                + "WHERE a.statut = 'ACTIF' AND a.dateFin < :today")
                .setParameter("today", LocalDate.now())
                .executeUpdate());
    }

    public void save(Abonnement a) {
        JpaUtil.run(em -> {
            if (a.getId() == null) {
                em.persist(a);
            } else {
                em.merge(a);
            }
        });
    }

    public void delete(Abonnement a) {
        JpaUtil.run(em -> em.remove(em.contains(a) ? a : em.merge(a)));
    }

    public long countActifs() {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(a) FROM Abonnement a WHERE a.statut = 'ACTIF'", Long.class)
                .getSingleResult());
    }

    public List<Abonnement> findActifsExpireBientot(int jours) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT a FROM Abonnement a WHERE a.statut = 'ACTIF' AND a.dateFin <= :limite "
                                + "ORDER BY a.dateFin", Abonnement.class)
                .setParameter("limite", LocalDate.now().plusDays(jours))
                .getResultList());
    }
}
