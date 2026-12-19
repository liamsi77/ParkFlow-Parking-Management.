package ma.parking.service;

import ma.parking.model.Tarif;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * MOTEUR DE TARIFICATION — règle métier centrale du système.
 *
 * <ul>
 *   <li>Durée facturée = entrée réelle → sortie réelle, arrondie à l'heure <b>supérieure</b>
 *       (une heure commencée est due) ; minimum facturé : 1 heure.</li>
 *   <li>Jours entiers facturés au tarif journalier (plus avantageux que 24 × tarif horaire),
 *       le reste de journée étant plafonné au tarif journalier : on ne paie jamais
 *       plus cher que le tarif du jour.</li>
 *   <li>Si aucun tarif journalier : plafond quotidien implicite = 24 × tarif horaire.</li>
 * </ul>
 */
public final class PricingService {

    private PricingService() {
    }

    /** Prix total pour une durée en minutes selon un tarif. */
    public static BigDecimal calculer(int dureeMinutes, Tarif tarif) {
        if (tarif == null || tarif.getPrixHeure() == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal prixHeure = tarif.getPrixHeure();
        BigDecimal prixJour = tarif.getPrixJour();

        int minutes = Math.max(0, dureeMinutes);

        BigDecimal total;
        if (prixJour != null && prixJour.signum() > 0) {
            int joursComplets = minutes / (24 * 60);
            int resteMinutes = minutes % (24 * 60);
            total = prixJour.multiply(BigDecimal.valueOf(joursComplets));
            if (resteMinutes > 0) {
                BigDecimal heuresReste = BigDecimal.valueOf(ceilHeures(resteMinutes));
                BigDecimal prixReste = prixHeure.multiply(heuresReste);
                // Plafond : le reste de journée ne peut coûter plus qu'un jour entier
                total = total.add(prixReste.min(prixJour));
            }
        } else {
            int heuresTotales = ceilHeures(minutes);
            BigDecimal maxJour = prixHeure.multiply(BigDecimal.valueOf(24));
            BigDecimal brut = prixHeure.multiply(BigDecimal.valueOf(heuresTotales));
            // Dès que le cumul dépasse 24 h, bascule sur le plafond journalier
            int jours = minutes / (24 * 60);
            if (jours > 0) {
                BigDecimal maxTotal = maxJour.multiply(BigDecimal.valueOf(jours + 1));
                total = brut.min(maxTotal);
            } else {
                total = brut;
            }
        }

        // Minimum facturé : 1 heure
        if (total.compareTo(prixHeure) < 0) {
            total = prixHeure;
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private static int ceilHeures(int minutes) {
        if (minutes <= 0) {
            return 0;
        }
        return (minutes + 59) / 60;
    }

    /** Estimation du montant prévu (avant entrée réelle), à partir des dates planifiées. */
    public static BigDecimal estimer(java.time.LocalDateTime debut, java.time.LocalDateTime fin, Tarif tarif) {
        if (debut == null || fin == null || tarif == null || !fin.isAfter(debut)) {
            return BigDecimal.ZERO;
        }
        int minutes = (int) java.time.Duration.between(debut, fin).toMinutes();
        return calculer(minutes, tarif);
    }
}
