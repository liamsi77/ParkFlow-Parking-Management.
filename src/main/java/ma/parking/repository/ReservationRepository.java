package ma.parking.repository;

import ma.parking.config.JpaUtil;
import ma.parking.model.Reservation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;

public class ReservationRepository {

    public Optional<Reservation> findById(int id) {
        return JpaUtil.tx(em -> Optional.ofNullable(em.find(Reservation.class, id)));
    }

    public Optional<Reservation> findByCodeQr(String codeQr) {
        if (codeQr == null || codeQr.isBlank()) {
            return Optional.empty();
        }
        return JpaUtil.tx(em -> {
            List<Reservation> list = em.createQuery(
                            "SELECT r FROM Reservation r WHERE LOWER(r.codeQr) = :code", Reservation.class)
                    .setParameter("code", codeQr.trim().toLowerCase())
                    .getResultList();
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        });
    }

    /**
     * Recherche multi-critères (code QR, immatriculation, client, place, parking).
     *
     * @param viewerId si non nul, limite aux réservations du client (rôle CLIENT)
     */
    public List<Reservation> search(String q, String statut, Integer idParking, Integer viewerId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT r FROM Reservation r JOIN r.place pl JOIN pl.parking p "
                            + "JOIN r.vehicule v JOIN r.client c WHERE 1=1");
            Map<String, Object> params = new LinkedHashMap<>();
            if (q != null && !q.isBlank()) {
                jpql.append(" AND (LOWER(r.codeQr) LIKE :q OR LOWER(v.immatriculation) LIKE :q "
                        + "OR LOWER(c.nom) LIKE :q OR LOWER(c.prenom) LIKE :q "
                        + "OR LOWER(c.email) LIKE :q OR LOWER(pl.numeroPlace) LIKE :q)");
                params.put("q", "%" + q.trim().toLowerCase() + "%");
            }
            if (statut != null && !statut.isBlank()) {
                jpql.append(" AND r.statut = :statut");
                params.put("statut", Reservation.Statut.valueOf(statut));
            }
            if (idParking != null) {
                jpql.append(" AND p.id = :idp");
                params.put("idp", idParking);
            }
            if (viewerId != null) {
                jpql.append(" AND c.id = :uid");
                params.put("uid", viewerId);
            }
            jpql.append(" ORDER BY r.dateReservation DESC");
            var query = em.createQuery(jpql.toString(), Reservation.class);
            for (Map.Entry<String, Object> e : params.entrySet()) {
                query.setParameter(e.getKey(), e.getValue());
            }
            return query.getResultList();
        });
    }

    /** Réservations en attente d'entrée (confirmées / en attente, non démarrées). */
    public List<Reservation> findEnAttenteEntree(Integer viewerId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT r FROM Reservation r WHERE r.statut IN ('EN_ATTENTE','CONFIRMEE') "
                            + "AND r.entreeReelle IS NULL");
            if (viewerId != null) {
                jpql.append(" AND r.client.id = :uid");
            }
            jpql.append(" ORDER BY r.dateDebutPrevue");
            var query = em.createQuery(jpql.toString(), Reservation.class);
            if (viewerId != null) {
                query.setParameter("uid", viewerId);
            }
            return query.getResultList();
        });
    }

    /** Véhicules actuellement garés. */
    public List<Reservation> findEnCours(Integer viewerId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT r FROM Reservation r WHERE r.statut = 'EN_COURS'");
            if (viewerId != null) {
                jpql.append(" AND r.client.id = :uid");
            }
            jpql.append(" ORDER BY r.entreeReelle");
            var query = em.createQuery(jpql.toString(), Reservation.class);
            if (viewerId != null) {
                query.setParameter("uid", viewerId);
            }
            return query.getResultList();
        });
    }

    /**
     * Règle métier : détection de chevauchement sur une même place.
     * Une place ne peut être réservée que si aucune réservation active
     * (EN_ATTENTE / CONFIRMEE / EN_COURS) ne couvre l'intervalle demandé.
     */
    public boolean existeChevauchement(int idPlace, java.time.LocalDateTime debut,
                                       java.time.LocalDateTime fin, Integer excludeId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT COUNT(r) FROM Reservation r WHERE r.place.id = :place "
                            + "AND r.statut IN ('EN_ATTENTE','CONFIRMEE','EN_COURS') "
                            + "AND r.dateDebutPrevue < :fin AND r.dateFinPrevue > :debut");
            if (excludeId != null) {
                jpql.append(" AND r.id <> :excludeId");
            }
            var query = em.createQuery(jpql.toString(), Long.class)
                    .setParameter("place", idPlace)
                    .setParameter("debut", debut)
                    .setParameter("fin", fin);
            if (excludeId != null) {
                query.setParameter("excludeId", excludeId);
            }
            return query.getSingleResult() > 0;
        });
    }

    public List<Reservation> findByStatutIn(List<Reservation.Statut> statuts) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT r FROM Reservation r WHERE r.statut IN :statuts ORDER BY r.dateReservation DESC",
                        Reservation.class)
                .setParameter("statuts", statuts)
                .getResultList());
    }

    public void save(Reservation r) {
        JpaUtil.run(em -> {
            if (r.getId() == null) {
                em.persist(r);
            } else {
                em.merge(r);
            }
        });
    }

    public void delete(Reservation r) {
        JpaUtil.run(em -> em.remove(em.contains(r) ? r : em.merge(r)));
    }

    public long countAll() {
        return JpaUtil.tx(em -> em.createQuery("SELECT COUNT(r) FROM Reservation r", Long.class)
                .getSingleResult());
    }

    public long countActives() {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(r) FROM Reservation r WHERE r.statut IN "
                                + "('EN_ATTENTE','CONFIRMEE','EN_COURS')", Long.class)
                .getSingleResult());
    }

    /** Nombre de réservations dans un état donné (KPI de tableau de bord). */
    public long countStatut(Reservation.Statut statut) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(r) FROM Reservation r WHERE r.statut = :s", Long.class)
                .setParameter("s", statut)
                .getSingleResult());
    }

    /**
     * Arrivées prévues le jour J : réservations dont l'arrivée est planifiée
     * ce jour-là et qui ne sont pas encore entrées.
     */
    public long countEntreesPrevue(java.time.LocalDate jour) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(r) FROM Reservation r "
                                + "WHERE r.entreeReelle IS NULL "
                                + "AND r.statut IN ('EN_ATTENTE','CONFIRMEE') "
                                + "AND r.dateDebutPrevue >= :debut AND r.dateDebutPrevue < :fin",
                        Long.class)
                .setParameter("debut", jour.atStartOfDay())
                .setParameter("fin", jour.plusDays(1).atStartOfDay())
                .getSingleResult());
    }

    /** Départs prévus le jour J : véhicules garés dont le départ est attendu. */
    public long countSortiesPrevue(java.time.LocalDate jour) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(r) FROM Reservation r "
                                + "WHERE r.statut = 'EN_COURS' "
                                + "AND r.dateFinPrevue >= :debut AND r.dateFinPrevue < :fin",
                        Long.class)
                .setParameter("debut", jour.atStartOfDay())
                .setParameter("fin", jour.plusDays(1).atStartOfDay())
                .getSingleResult());
    }

    /** Les N réservations les plus récentes (activité récente administrateur). */
    public List<Reservation> findRecentes(int limite) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT r FROM Reservation r ORDER BY r.dateReservation DESC",
                        Reservation.class)
                .setMaxResults(limite)
                .getResultList());
    }

    /** Les N réservations dans un état donné, anciennes d'abord (file de travail). */
    public List<Reservation> findStatut(Reservation.Statut statut, int limite) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT r FROM Reservation r WHERE r.statut = :s "
                                + "ORDER BY r.dateReservation ASC",
                        Reservation.class)
                .setParameter("s", statut)
                .setMaxResults(limite)
                .getResultList());
    }
}
