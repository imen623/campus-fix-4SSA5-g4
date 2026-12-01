package tn.esprit.campusfix.user.exception;

public class UserAlreadyExistsException extends RuntimeException {

    public UserAlreadyExistsException(String field) {
        super("La valeur du champ " + field + " est deja utilisée par un autre utilisateur");
    }
}
