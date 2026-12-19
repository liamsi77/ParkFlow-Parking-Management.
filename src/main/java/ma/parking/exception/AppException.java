package ma.parking.exception;

/**
 * Exception de base de l'application. Transporte un message destiné à l'utilisateur
 * (jamais de détail technique qui pourrait fuiter vers l'interface).
 */
public class AppException extends RuntimeException {

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }

    /** Message sûr à afficher dans l'interface. */
    public String getUserMessage() {
        return getMessage();
    }
}
