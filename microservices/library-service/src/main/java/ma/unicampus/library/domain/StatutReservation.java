package ma.unicampus.library.domain;

public enum StatutReservation {
    EN_ATTENTE,
    /** Un exemplaire est mis de côté, l'étudiant doit venir le chercher. */
    PRETE,
    HONOREE,
    ANNULEE,
    EXPIREE
}
