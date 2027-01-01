package ma.unicampus.internship.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import ma.unicampus.commun.erreurs.ConflitException;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Convention de stage. Chaque méthode refuse une étape faite dans le désordre (F-20). */
@Entity
@Table(name = "conventions")
public class Convention {

    /** RM-05 : en dessous de 8/20, le stage est à risque. */
    public static final BigDecimal NOTE_MINIMALE = BigDecimal.valueOf(8);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    /** Donnée à l'étudiant au dépôt, avant que la demande soit traitée. */
    @Column(nullable = false, unique = true)
    private String reference;

    @Column(name = "etudiant_id", nullable = false)
    private Long etudiantId;

    @Column(name = "filiere_code", nullable = false)
    private String filiereCode;

    @Column(nullable = false)
    private String entreprise;

    @Column(nullable = false)
    private String sujet;

    @Column(name = "encadrant_email", nullable = false)
    private String encadrantEmail;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutConvention statut = StatutConvention.DEPOSEE;

    @Column(name = "signataire_entreprise")
    private String signataireEntreprise;

    @Column(name = "note_entreprise")
    private BigDecimal noteEntreprise;

    @Column(name = "note_encadrant")
    private BigDecimal noteEncadrant;

    @Column(name = "motif_interruption")
    private String motifInterruption;

    protected Convention() {
    }

    public Convention(String reference, Long etudiantId, String filiereCode, String entreprise, String sujet,
                      String encadrantEmail, LocalDate dateDebut, LocalDate dateFin) {
        this.reference = reference;
        this.etudiantId = etudiantId;
        this.filiereCode = filiereCode;
        this.entreprise = entreprise;
        this.sujet = sujet;
        this.encadrantEmail = encadrantEmail;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
    }

    public void valider() {
        exiger(StatutConvention.DEPOSEE);
        statut = StatutConvention.VALIDEE_ENCADRANT;
    }

    public void signer(String signataire) {
        exiger(StatutConvention.VALIDEE_ENCADRANT);
        signataireEntreprise = signataire;
        statut = StatutConvention.SIGNEE_ENTREPRISE;
    }

    public void demarrer(LocalDate aujourdhui) {
        exiger(StatutConvention.SIGNEE_ENTREPRISE);
        if (aujourdhui.isBefore(dateDebut)) {
            throw new ConflitException("Le stage ne commence que le " + dateDebut + ".");
        }
        statut = StatutConvention.EN_COURS;
    }

    /** EVALUEE quand l'entreprise et l'encadrant ont tous deux noté. Renvoie vrai si le stage est à risque. */
    public boolean evaluer(SourceEvaluation source, BigDecimal note) {
        exiger(StatutConvention.EN_COURS);
        if ((source == SourceEvaluation.ENTREPRISE ? noteEntreprise : noteEncadrant) != null) {
            throw new ConflitException("Cette évaluation est déjà enregistrée.");
        }
        if (source == SourceEvaluation.ENTREPRISE) {
            noteEntreprise = note;
        } else {
            noteEncadrant = note;
        }
        if (noteEntreprise != null && noteEncadrant != null) {
            statut = StatutConvention.EVALUEE;
        }
        return note.compareTo(NOTE_MINIMALE) < 0;
    }

    public void interrompre(String motif) {
        exiger(StatutConvention.EN_COURS);
        motifInterruption = motif;
        statut = StatutConvention.INTERROMPUE;
    }

    private void exiger(StatutConvention attendu) {
        if (statut != attendu) {
            throw new ConflitException("Étape impossible : la convention est " + statut + ", pas " + attendu + ".");
        }
    }

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public String getFiliereCode() {
        return filiereCode;
    }

    public String getEntreprise() {
        return entreprise;
    }

    public String getSujet() {
        return sujet;
    }

    public String getEncadrantEmail() {
        return encadrantEmail;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public StatutConvention getStatut() {
        return statut;
    }

    public String getSignataireEntreprise() {
        return signataireEntreprise;
    }

    public BigDecimal getNoteEntreprise() {
        return noteEntreprise;
    }

    public BigDecimal getNoteEncadrant() {
        return noteEncadrant;
    }

    public String getMotifInterruption() {
        return motifInterruption;
    }
}
