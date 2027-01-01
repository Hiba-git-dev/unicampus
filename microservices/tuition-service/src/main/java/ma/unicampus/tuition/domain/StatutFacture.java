package ma.unicampus.tuition.domain;

public enum StatutFacture {
    /** Ministère indisponible : montant provisoire, recalcul automatique (RM-03). */
    EN_ATTENTE_MINISTERE,
    EMISE,
    PARTIELLEMENT_PAYEE,
    PAYEE
}
