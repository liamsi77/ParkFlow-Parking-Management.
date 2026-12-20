package ma.parking.repository;

import ma.parking.config.JpaUtil;

import java.math.BigDecimal;
import java.util.List;

/**
 * Requêtes d'agrégation pour le tableau de bord et les statistiques
 * (SQL natif pour les fonctions DATE/GROUP BY de MySQL).
 */
public class StatsRepository {

    private static BigDecimal dec(Object o) {
        if (o == null) {
            return BigDecimal.ZERO;
        }
        if (o instanceof BigDecimal bd) {
            return bd;
        }
        return new java.math.BigDecimal(o.toString());
    }

    public BigDecimal revenueJour() {
        return JpaUtil.tx(em -> dec(em.createNativeQuery(
                        "SELECT COALESCE(SUM(montant),0) FROM paiement "
                                + "WHERE statut='VALIDE' AND DATE(date_paiement) = CURDATE()")
                .getSingleResult()));
    }

    public BigDecimal revenueMois() {
        return JpaUtil.tx(em -> dec(em.createNativeQuery(
                        "SELECT COALESCE(SUM(montant),0) FROM paiement "
                                + "WHERE statut='VALIDE' AND YEAR(date_paiement)=YEAR(CURDATE()) "
                                + "AND MONTH(date_paiement)=MONTH(CURDATE())")
                .getSingleResult()));
    }

    public BigDecimal revenueTotal() {
        return JpaUtil.tx(em -> dec(em.createNativeQuery(
                        "SELECT COALESCE(SUM(montant),0) FROM paiement WHERE statut='VALIDE'")
                .getSingleResult()));
    }

    public long entreesJour() {
        return JpaUtil.tx(em -> ((Number) em.createNativeQuery(
                        "SELECT COUNT(*) FROM reservation WHERE entree_reelle >= CURDATE()")
                .getSingleResult()).longValue());
    }

    public long sortiesJour() {
        return JpaUtil.tx(em -> ((Number) em.createNativeQuery(
                        "SELECT COUNT(*) FROM reservation WHERE sortie_reelle >= CURDATE()")
                .getSingleResult()).longValue());
    }

    public long placesTotal() {
        return JpaUtil.tx(em -> ((Number) em.createNativeQuery("SELECT COUNT(*) FROM place")
                .getSingleResult()).longValue());
    }

    public long placesOccupees() {
        return JpaUtil.tx(em -> ((Number) em.createNativeQuery(
                        "SELECT COUNT(*) FROM place WHERE statut='OCCUPEE'")
                .getSingleResult()).longValue());
    }

    /** [id_parking, nom, occupees, libres, reservees, hors_service, total] par parking. */
    public List<Object[]> occupationParParking() {
        return JpaUtil.tx(em -> em.createNativeQuery(
                        "SELECT p.id_parking, p.nom, "
                                + "SUM(pl.statut='OCCUPEE'), SUM(pl.statut='LIBRE'), "
                                + "SUM(pl.statut='RESERVEE'), SUM(pl.statut='HORS_SERVICE'), COUNT(*) "
                                + "FROM place pl JOIN parking p ON p.id_parking = pl.id_parking "
                                + "GROUP BY p.id_parking, p.nom ORDER BY p.nom")
                .getResultList());
    }

    /** [jour 'YYYY-MM-DD', montant] sur N jours, jours sans paiement exclus. */
    public List<Object[]> revenueParJour(int jours) {
        return JpaUtil.tx(em -> em.createNativeQuery(
                        "SELECT DATE_FORMAT(date_paiement, '%Y-%m-%d') AS j, COALESCE(SUM(montant),0) "
                                + "FROM paiement WHERE statut='VALIDE' AND date_paiement >= DATE_SUB(CURDATE(), INTERVAL ? DAY) "
                                + "GROUP BY j ORDER BY j")
                .setParameter(1, jours)
                .getResultList());
    }

    /** [mois 'YYYY-MM', montant] sur N mois. */
    public List<Object[]> revenueMensuel(int mois) {
        return JpaUtil.tx(em -> em.createNativeQuery(
                        "SELECT DATE_FORMAT(date_paiement, '%Y-%m') AS m, COALESCE(SUM(montant),0) "
                                + "FROM paiement WHERE statut='VALIDE' AND date_paiement >= DATE_SUB(CURDATE(), INTERVAL ? MONTH) "
                                + "GROUP BY m ORDER BY m")
                .setParameter(1, mois)
                .getResultList());
    }

    /** [statut, count] */
    public List<Object[]> reservationsParStatut() {
        return JpaUtil.tx(em -> em.createNativeQuery(
                        "SELECT statut, COUNT(*) FROM reservation GROUP BY statut")
                .getResultList());
    }

    /** [mode, count, montant] */
    public List<Object[]> paiementsParMode() {
        return JpaUtil.tx(em -> em.createNativeQuery(
                        "SELECT mode_paiement, COUNT(*), COALESCE(SUM(montant),0) FROM paiement "
                                + "WHERE statut='VALIDE' GROUP BY mode_paiement")
                .getResultList());
    }

    /** [nom_parking, montant] — top 5 en revenus. */
    public List<Object[]> topParkings(int limit) {
        return JpaUtil.tx(em -> em.createNativeQuery(
                        "SELECT p.nom, COALESCE(SUM(pa.montant),0) "
                                + "FROM paiement pa "
                                + "JOIN reservation r ON r.id_reservation = pa.id_reservation "
                                + "JOIN place pl ON pl.id_place = r.id_place "
                                + "JOIN parking p ON p.id_parking = pl.id_parking "
                                + "WHERE pa.statut='VALIDE' "
                                + "GROUP BY p.nom ORDER BY 2 DESC LIMIT " + limit)
                .getResultList());
    }

    /** Paiements du mois par jour pour le sparkline du tableau de bord (client inclus). */
    public List<Object[]> paiementsJours(int jours, Integer idClient) {
        return JpaUtil.tx(em -> {
            String sql = "SELECT DATE_FORMAT(pa.date_paiement, '%Y-%m-%d') AS j, COALESCE(SUM(pa.montant),0) "
                    + "FROM paiement pa JOIN reservation r ON r.id_reservation = pa.id_reservation "
                    + "WHERE pa.statut='VALIDE' AND pa.date_paiement >= DATE_SUB(CURDATE(), INTERVAL ? DAY)";
            if (idClient != null) {
                sql += " AND r.id_utilisateur = ?";
            }
            sql += " GROUP BY j ORDER BY j";
            var query = em.createNativeQuery(sql).setParameter(1, jours);
            if (idClient != null) {
                query.setParameter(2, idClient);
            }
            return query.getResultList();
        });
    }

    public long countClients() {
        return JpaUtil.tx(em -> ((Number) em.createNativeQuery(
                        "SELECT COUNT(*) FROM utilisateur WHERE role='CLIENT'")
                .getSingleResult()).longValue());
    }

    /**
     * Réservations terminées dont il reste un solde à encaisser :
     * montant total strictement supérieur à la somme des paiements validés.
     * Requête native alignée sur le calcul de {@code PaiementService}.
     */
    public long countReservationsAvecSolde() {
        return JpaUtil.tx(em -> ((Number) em.createNativeQuery(
                        "SELECT COUNT(*) FROM reservation r WHERE r.statut = 'TERMINEE' "
                                + "AND r.montant_total > COALESCE((" +
                                "SELECT SUM(p.montant) FROM paiement p "
                                + "WHERE p.id_reservation = r.id_reservation AND p.statut = 'VALIDE'), 0)")
                .getSingleResult()).longValue());
    }
}
