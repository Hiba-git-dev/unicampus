package ma.unicampus.notification.domain;

public enum StatutEnvoi {
    A_ENVOYER,
    ENVOYEE,
    /** Abandon après trop de tentatives ; la notification reste dans l'historique. */
    ECHEC
}
