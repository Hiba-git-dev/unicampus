package ma.unicampus.notification.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Duration;
import java.time.Instant;

/** Historique d'une notification (F-27) et suivi de son envoi (F-26). */
@Document("notifications")
public class Notification {

    private static final int TENTATIVES_MAX = 30;

    @Id
    private String id;

    @Version
    private Long version;

    /** Identifiant du message JMS : un message reçu deux fois n'est traité qu'une fois. */
    @Indexed(unique = true)
    private String eventId;

    /** Email de l'utilisateur ; vide tant que le cœur n'a pas donné l'email de l'étudiant. */
    @Indexed
    private String destinataire;
    private Long etudiantId;
    private String telephone;

    private String type;
    private String titre;
    private String message;
    private String lien;
    private Instant date;
    private boolean lue;

    @Indexed
    private StatutEnvoi statut = StatutEnvoi.A_ENVOYER;
    private boolean tempsReelEnvoye;
    private boolean emailEnvoye;
    private int tentatives;
    private Instant prochainEssai;

    protected Notification() {
    }

    public Notification(String eventId, String destinataire, Long etudiantId, String type, String titre,
                        String message, String lien, Instant date) {
        this.eventId = eventId;
        this.destinataire = destinataire;
        this.etudiantId = etudiantId;
        this.type = type;
        this.titre = titre;
        this.message = message;
        this.lien = lien;
        this.date = date;
        this.prochainEssai = date;
    }

    public void adresser(String email, String telephone) {
        this.destinataire = email;
        this.telephone = telephone;
    }

    public void marquerLue() {
        this.lue = true;
    }

    public void tempsReelEnvoye() {
        this.tempsReelEnvoye = true;
    }

    public void emailEnvoye() {
        this.emailEnvoye = true;
    }

    public void terminer() {
        this.statut = StatutEnvoi.ENVOYEE;
    }

    /** Attente doublée à chaque échec : 5 s, 10 s, 20 s... 10 minutes au maximum. */
    public void reporter(Instant maintenant) {
        tentatives++;
        if (tentatives >= TENTATIVES_MAX) {
            statut = StatutEnvoi.ECHEC;
        }
        long secondes = Math.min(600, 5L << Math.min(tentatives - 1, 7));
        prochainEssai = maintenant.plus(Duration.ofSeconds(secondes));
    }

    public String getId() {
        return id;
    }

    public String getDestinataire() {
        return destinataire;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public String getTelephone() {
        return telephone;
    }

    public String getType() {
        return type;
    }

    public String getTitre() {
        return titre;
    }

    public String getMessage() {
        return message;
    }

    public String getLien() {
        return lien;
    }

    public Instant getDate() {
        return date;
    }

    public boolean isLue() {
        return lue;
    }

    public StatutEnvoi getStatut() {
        return statut;
    }

    public boolean isTempsReelEnvoye() {
        return tempsReelEnvoye;
    }

    public boolean isEmailEnvoye() {
        return emailEnvoye;
    }

    public Instant getProchainEssai() {
        return prochainEssai;
    }
}
