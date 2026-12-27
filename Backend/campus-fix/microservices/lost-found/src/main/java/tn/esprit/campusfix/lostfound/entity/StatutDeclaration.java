package tn.esprit.campusfix.lostfound.entity;

public enum StatutDeclaration {
    EN_ATTENTE,
    RESOLU,
    FERME,
    ARCHIVE;

    /**
     * EN_ATTENTE -> RESOLU, FERME, ARCHIVE ; FERME -> EN_ATTENTE, ARCHIVE ; RESOLU -> ARCHIVE.
     * Un objet restitue (RESOLU) ne peut donc plus etre remis en circulation.
     */
    public boolean peutPasserA(StatutDeclaration cible) {
        if (this == cible) {
            return true;
        }
        return switch (this) {
            case EN_ATTENTE -> true;
            case FERME -> cible == EN_ATTENTE || cible == ARCHIVE;
            case RESOLU -> cible == ARCHIVE;
            case ARCHIVE -> false;
        };
    }
}
