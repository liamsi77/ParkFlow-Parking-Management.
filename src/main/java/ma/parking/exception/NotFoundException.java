package ma.parking.exception;

/** Ressource introuvable (404 applicatif). */
public class NotFoundException extends AppException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException of(String ressource, Object id) {
        return new NotFoundException(ressource + " introuvable (id=" + id + ").");
    }
}
