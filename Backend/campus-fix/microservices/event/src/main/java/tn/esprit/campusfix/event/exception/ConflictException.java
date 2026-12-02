package tn.esprit.campusfix.event.exception;

/**
 * Exception levée en cas de conflit avec l'état actuel de la ressource ou règle métier (HTTP 409).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
