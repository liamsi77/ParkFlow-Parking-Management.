package ma.parking.exception;

/** Violation d'une règle métier (conflit de réservation, solde dépassé, ...). */
public class BusinessException extends AppException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
