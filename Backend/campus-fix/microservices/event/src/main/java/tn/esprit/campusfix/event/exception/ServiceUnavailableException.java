package tn.esprit.campusfix.event.exception;

/**
 * Exception levée lorsqu'un service distant requis est indisponible (HTTP 503).
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
