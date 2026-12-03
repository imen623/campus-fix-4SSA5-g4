package tn.esprit.campusfix.event.exception;

/**
 * Exception levée lorsqu'une ressource demandée n'est pas trouvée (HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
