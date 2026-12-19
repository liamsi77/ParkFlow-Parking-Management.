package ma.parking.exception;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Échec de validation de formulaire : porte la liste des erreurs par champ.
 * Les servlets la captent pour réafficher le formulaire avec les messages.
 */
public class ValidationException extends AppException {

    private final Map<String, String> errors = new LinkedHashMap<>();

    public ValidationException() {
        super("Veuillez corriger les erreurs du formulaire.");
    }

    public ValidationException(String field, String message) {
        super(message);
        errors.put(field, message);
    }

    public ValidationException add(String field, String message) {
        errors.put(field, message);
        return this;
    }

    public ValidationException merge(Map<String, String> other) {
        errors.putAll(other);
        return this;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

    @Override
    public String getUserMessage() {
        if (errors.size() == 1) {
            return errors.values().iterator().next();
        }
        return "Le formulaire contient " + errors.size() + " erreur(s).";
    }
}
