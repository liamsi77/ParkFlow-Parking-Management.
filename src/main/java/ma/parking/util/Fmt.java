package ma.parking.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatage à la présentation — exposé aux JSP via le TLD {@code /tags/app}.
 * (Les JSP ne manipulent jamais {@code LocalDateTime} ou {@code BigDecimal} bruts.)
 */
public final class Fmt {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.FRANCE);
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE);
    private static final DateTimeFormatter T = DateTimeFormatter.ofPattern("HH:mm", Locale.FRANCE);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.FRANCE);

    private Fmt() {
    }

    public static String dt(LocalDateTime v) {
        return v == null ? "—" : DT.format(v);
    }

    public static String d(LocalDate v) {
        return v == null ? "—" : D.format(v);
    }

    public static String t(LocalTime v) {
        return v == null ? "—" : T.format(v);
    }

    public static String month(LocalDateTime v) {
        return v == null ? "—" : MONTH.format(v);
    }

    /** Montant monétaire : « 1 250,00 DH » */
    public static String money(Number v) {
        if (v == null) {
            return "0,00 DH";
        }
        double value = v.doubleValue();
        return String.format(Locale.FRANCE, "%,.2f DH", value);
    }

    /** Durée en minutes → « 2 h 30 min », « 1 j 3 h », « 45 min » */
    public static String dur(int minutes) {
        if (minutes <= 0) {
            return "0 min";
        }
        int days = minutes / (24 * 60);
        int hours = (minutes % (24 * 60)) / 60;
        int mins = minutes % 60;
        StringBuilder sb = new StringBuilder();
        if (days > 0) {
            sb.append(days).append(" j");
        }
        if (hours > 0) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(hours).append(" h");
        }
        if (mins > 0 && days == 0) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(mins).append(" min");
        }
        return sb.toString();
    }

    /** Classe CSS de badge selon un statut (enum MySQL). */
    public static String badge(String statut) {
        if (statut == null) {
            return "badge badge-muted";
        }
        return switch (statut) {
            case "ACTIF", "OUVERT", "VALIDE", "PAYE", "LIBRE", "CONFIRMEE", "TERMINEE" -> "badge badge-success";
            case "EN_ATTENTE", "PARTIEL", "RESERVEE", "MAINTENANCE" -> "badge badge-warning";
            case "EN_COURS", "OCCUPEE" -> "badge badge-info";
            case "INACTIF", "FERME", "ANNULE", "ANNULEE", "REFUSE", "REMBOURSE",
                 "HORS_SERVICE", "EXPIRE", "NON_PAYE" -> "badge badge-danger";
            default -> "badge badge-muted";
        };
    }

    public static String initials(String nom, String prenom) {
        String n = nom == null ? "" : nom.trim();
        String p = prenom == null ? "" : prenom.trim();
        String i = (p.isEmpty() ? "" : Character.toUpperCase(p.charAt(0)) + "")
                + (n.isEmpty() ? "" : Character.toUpperCase(n.charAt(0)) + "");
        return i.isEmpty() ? "?" : i;
    }

    public static String pct(double value) {
        return String.format(Locale.FRANCE, "%.1f %%", value);
    }

    public static BigDecimal round2(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v.setScale(2, RoundingMode.HALF_UP);
    }
}
