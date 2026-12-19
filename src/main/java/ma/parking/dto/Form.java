package ma.parking.dto;

import ma.parking.exception.ValidationException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Base des formulaires : collecte des erreurs par champ (format + règles métier)
 * et déclenchement de {@link ValidationException} quand le formulaire est invalide.
 */
public abstract class Form {

    public final Map<String, String> errors = new LinkedHashMap<>();

    public boolean isValid() {
        return errors.isEmpty();
    }

    public void error(String field, String message) {
        errors.putIfAbsent(field, message);
    }

    /** Lance ValidationException s'il reste des erreurs. */
    public void check() {
        if (!errors.isEmpty()) {
            throw new ValidationException().merge(errors);
        }
    }
}
