package ma.parking.repository;

import ma.parking.config.JpaUtil;
import ma.parking.model.Utilisateur;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;

public class UtilisateurRepository {

    public Optional<Utilisateur> findById(int id) {
        return JpaUtil.tx(em -> Optional.ofNullable(em.find(Utilisateur.class, id)));
    }

    public Optional<Utilisateur> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return JpaUtil.tx(em -> {
            List<Utilisateur> list = em.createQuery(
                            "SELECT u FROM Utilisateur u WHERE LOWER(u.email) = :email", Utilisateur.class)
                    .setParameter("email", email.trim().toLowerCase())
                    .getResultList();
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        });
    }

    public List<Utilisateur> search(String q, String role, String statut) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT u FROM Utilisateur u WHERE 1=1");
            Map<String, Object> params = new LinkedHashMap<>();
            if (q != null && !q.isBlank()) {
                jpql.append(" AND (LOWER(u.nom) LIKE :q OR LOWER(u.prenom) LIKE :q "
                        + "OR LOWER(u.email) LIKE :q OR u.telephone LIKE :q)");
                params.put("q", "%" + q.trim().toLowerCase() + "%");
            }
            if (role != null && !role.isBlank()) {
                jpql.append(" AND u.role = :role");
                params.put("role", Utilisateur.Role.valueOf(role));
            }
            if (statut != null && !statut.isBlank()) {
                jpql.append(" AND u.statut = :statut");
                params.put("statut", Utilisateur.Statut.valueOf(statut));
            }
            jpql.append(" ORDER BY u.dateCreation DESC");
            var query = em.createQuery(jpql.toString(), Utilisateur.class);
            for (Map.Entry<String, Object> e : params.entrySet()) {
                query.setParameter(e.getKey(), e.getValue());
            }
            return query.getResultList();
        });
    }

    public boolean existsByEmail(String email, Integer excludeId) {
        return JpaUtil.tx(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT COUNT(u) FROM Utilisateur u WHERE LOWER(u.email) = :email");
            if (excludeId != null) {
                jpql.append(" AND u.id <> :excludeId");
            }
            var query = em.createQuery(jpql.toString(), Long.class)
                    .setParameter("email", email.trim().toLowerCase());
            if (excludeId != null) {
                query.setParameter("excludeId", excludeId);
            }
            return query.getSingleResult() > 0;
        });
    }

    public void save(Utilisateur u) {
        JpaUtil.run(em -> {
            if (u.getId() == null) {
                em.persist(u);
            } else {
                em.merge(u);
            }
        });
    }

    public void delete(Utilisateur u) {
        JpaUtil.run(em -> em.remove(em.contains(u) ? u : em.merge(u)));
    }

    public long countAll() {
        return JpaUtil.tx(em -> em.createQuery("SELECT COUNT(u) FROM Utilisateur u", Long.class)
                .getSingleResult());
    }

    public long countByRole(Utilisateur.Role role) {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(u) FROM Utilisateur u WHERE u.role = :r", Long.class)
                .setParameter("r", role)
                .getSingleResult());
    }

    public long countActifs() {
        return JpaUtil.tx(em -> em.createQuery(
                        "SELECT COUNT(u) FROM Utilisateur u WHERE u.statut = 'ACTIF'", Long.class)
                .getSingleResult());
    }

    /** L'utilisateur est-il référencé (véhicules, réservations, abonnements) ? */
    public boolean hasReferences(int id) {
        return JpaUtil.tx(em -> {
            Number n = (Number) em.createNativeQuery(
                            "SELECT (SELECT COUNT(*) FROM vehicule WHERE id_utilisateur = ?) "
                                    + "+ (SELECT COUNT(*) FROM reservation WHERE id_utilisateur = ?) "
                                    + "+ (SELECT COUNT(*) FROM abonnement WHERE id_utilisateur = ?)")
                    .setParameter(1, id)
                    .setParameter(2, id)
                    .setParameter(3, id)
                    .getSingleResult();
            return n.longValue() > 0;
        });
    }
}
