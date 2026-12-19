package ma.parking.util;

import jakarta.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Lecture/parse des paramètres de formulaire avec collecte d'erreurs par champ.
 * Aucune valeur n'est jamais renvoyée sans validation.
 */
public final class Parse {

    private Parse() {
    }

    public static String str(HttpServletRequest req, String field) {
        String v = req.getParameter(field);
        if (v == null) {
            return null;
        }
        v = v.trim();
        return v.isEmpty() ? null : v;
    }

    public static String required(HttpServletRequest req, String field, String label,
                                  Map<String, String> errors, int maxLength) {
        String v = str(req, field);
        if (v == null) {
            errors.put(field, label + " est obligatoire.");
            return null;
        }
        if (v.length() > maxLength) {
            errors.put(field, label + " ne doit pas dépasser " + maxLength + " caractères.");
            return null;
        }
        return v;
    }

    public static LocalDateTime dateTime(HttpServletRequest req, String field, String label,
                                          Map<String, String> errors) {
        String v = str(req, field);
        if (v == null) {
            errors.put(field, label + " est obligatoire.");
            return null;
        }
        try {
            return LocalDateTime.parse(v);
        } catch (DateTimeParseException e) {
            errors.put(field, label + " : format invalide.");
            return null;
        }
    }

    public static LocalDate date(HttpServletRequest req, String field, String label,
                                 Map<String, String> errors) {
        String v = str(req, field);
        if (v == null) {
            errors.put(field, label + " est obligatoire.");
            return null;
        }
        try {
            return LocalDate.parse(v);
        } catch (DateTimeParseException e) {
            errors.put(field, label + " : format invalide.");
            return null;
        }
    }

    public static LocalTime time(HttpServletRequest req, String field, String label,
                                 Map<String, String> errors) {
        String v = str(req, field);
        if (v == null) {
            return null; // facultatif
        }
        try {
            return LocalTime.parse(v);
        } catch (DateTimeParseException e) {
            errors.put(field, label + " : format invalide (HH:mm).");
            return null;
        }
    }

    public static BigDecimal decimal(HttpServletRequest req, String field, String label,
                                     Map<String, String> errors, boolean required) {
        String v = str(req, field);
        if (v == null) {
            if (required) {
                errors.put(field, label + " est obligatoire.");
            }
            return null;
        }
        try {
            BigDecimal d = new BigDecimal(v.replace(',', '.'));
            if (d.scale() > 2) {
                errors.put(field, label + " : maximum 2 décimales.");
                return null;
            }
            return d;
        } catch (NumberFormatException e) {
            errors.put(field, label + " : nombre invalide.");
            return null;
        }
    }

    public static int intParam(HttpServletRequest req, String field, String label,
                               Map<String, String> errors) {
        String v = str(req, field);
        if (v == null) {
            errors.put(field, label + " est obligatoire.");
            return -1;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            errors.put(field, label + " : nombre invalide.");
            return -1;
        }
    }
}
