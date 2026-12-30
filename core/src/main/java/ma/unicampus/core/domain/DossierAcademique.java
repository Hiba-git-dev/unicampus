package ma.unicampus.core.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "dossiers_academiques")
@NamedQuery(
        name = DossierAcademique.FIND_BY_ETUDIANT_ID,
        query = "SELECT d FROM DossierAcademique d WHERE d.etudiant.id = :etudiantId"
)
public class DossierAcademique {

    public static final String FIND_BY_ETUDIANT_ID = "DossierAcademique.findByEtudiantId";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false, unique = true)
    private Etudiant etudiant;

    @Column(length = 200)
    private String parcours;

    @Column(length = 20)
    private String promotion;

    @Column(name = "credits_ects_valides", nullable = false)
    private int creditsEctsValides;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Instant dateCreation;

    @Column(name = "date_modification")
    private Instant dateModification;

    @OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DiplomeAnterieur> diplomes = new ArrayList<>();

    @OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Sanction> sanctions = new ArrayList<>();

    @OneToMany(mappedBy = "dossier", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PieceJustificative> pieces = new ArrayList<>();

    protected DossierAcademique() {
    }

    public DossierAcademique(Etudiant etudiant, String parcours, String promotion, int creditsEctsValides) {
        this.etudiant = etudiant;
        this.parcours = parcours;
        this.promotion = promotion;
        this.creditsEctsValides = creditsEctsValides;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.dateCreation = now;
        this.dateModification = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.dateModification = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public String getParcours() {
        return parcours;
    }

    public void setParcours(String parcours) {
        this.parcours = parcours;
    }

    public String getPromotion() {
        return promotion;
    }

    public void setPromotion(String promotion) {
        this.promotion = promotion;
    }

    public int getCreditsEctsValides() {
        return creditsEctsValides;
    }

    public void setCreditsEctsValides(int creditsEctsValides) {
        this.creditsEctsValides = creditsEctsValides;
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public Instant getDateModification() {
        return dateModification;
    }

    public List<DiplomeAnterieur> getDiplomes() {
        return diplomes;
    }

    public List<Sanction> getSanctions() {
        return sanctions;
    }

    public List<PieceJustificative> getPieces() {
        return pieces;
    }
}
