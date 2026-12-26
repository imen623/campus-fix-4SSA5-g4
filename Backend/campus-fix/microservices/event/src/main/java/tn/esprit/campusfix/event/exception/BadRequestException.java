package tn.esprit.campusfix.event.exception;

/**
 * Exception levée lorsqu'une requête est invalide ou enfreint une règle métier (HTTP 400).
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
