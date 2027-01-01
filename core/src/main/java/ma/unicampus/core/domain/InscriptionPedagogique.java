package ma.unicampus.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(
        name = "inscriptions_pedagogiques",
        uniqueConstraints = @UniqueConstraint(columnNames = {"etudiant_id", "module_id"})
)
@NamedQueries({
        @NamedQuery(
                name = InscriptionPedagogique.SUM_CREDITS_ACTIFS_SEMESTRE,
                query = "SELECT COALESCE(SUM(i.module.creditsEcts), 0) FROM InscriptionPedagogique i "
                        + "WHERE i.etudiant.id = :etudiantId AND i.module.semestre.id = :semestreId "
                        + "AND i.statut IN (ma.unicampus.core.domain.StatutInscription.RESERVEE, "
                        + "ma.unicampus.core.domain.StatutInscription.VALIDEE)"
        ),
        @NamedQuery(
                name = InscriptionPedagogique.FIND_VALIDES_MODULE_IDS,
                query = "SELECT i.module.id FROM InscriptionPedagogique i "
                        + "WHERE i.etudiant.id = :etudiantId AND i.valideAcademiquement = true"
        ),
        @NamedQuery(
                name = InscriptionPedagogique.FIND_RESERVATIONS_EXPIREES,
                query = "SELECT i FROM InscriptionPedagogique i "
                        + "WHERE i.module.optionnel = true "
                        + "AND i.statut = ma.unicampus.core.domain.StatutInscription.RESERVEE "
                        + "AND i.dateReservation < :limite"
        ),
        @NamedQuery(
                name = InscriptionPedagogique.FIND_BY_ETUDIANT,
                query = "SELECT i FROM InscriptionPedagogique i WHERE i.etudiant.id = :etudiantId "
                        + "ORDER BY i.dateReservation DESC"
        )
})
public class InscriptionPedagogique {

    public static final String SUM_CREDITS_ACTIFS_SEMESTRE = "InscriptionPedagogique.sumCreditsActifsSemestre";
    public static final String FIND_VALIDES_MODULE_IDS = "InscriptionPedagogique.findValidesModuleIds";
    public static final String FIND_RESERVATIONS_EXPIREES = "InscriptionPedagogique.findReservationsExpirees";
    public static final String FIND_BY_ETUDIANT = "InscriptionPedagogique.findByEtudiant";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private Module module;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutInscription statut = StatutInscription.RESERVEE;

    @Column(name = "date_reservation", nullable = false)
    private Instant dateReservation;

    @Column(name = "date_validation")
    private Instant dateValidation;

    @Column(name = "valide_academiquement", nullable = false)
    private boolean valideAcademiquement;

    @Column(name = "forcee_par_responsable", nullable = false)
    private boolean forceeParResponsable;

    @Column(name = "justification_forcage", length = 1000)
    private String justificationForcage;

    protected InscriptionPedagogique() {
    }

    public InscriptionPedagogique(Etudiant etudiant, Module module, Instant dateReservation) {
        this.etudiant = etudiant;
        this.module = module;
        this.dateReservation = dateReservation;
        this.statut = StatutInscription.RESERVEE;
    }

    @PrePersist
    protected void onCreate() {
        if (this.dateReservation == null) {
            this.dateReservation = Instant.now();
        }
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

    public Module getModule() {
        return module;
    }

    public StatutInscription getStatut() {
        return statut;
    }

    public void setStatut(StatutInscription statut) {
        this.statut = statut;
    }

    public Instant getDateReservation() {
        return dateReservation;
    }

    public Instant getDateValidation() {
        return dateValidation;
    }

    public void setDateValidation(Instant dateValidation) {
        this.dateValidation = dateValidation;
    }

    public boolean isValideAcademiquement() {
        return valideAcademiquement;
    }

    public void setValideAcademiquement(boolean valideAcademiquement) {
        this.valideAcademiquement = valideAcademiquement;
    }

    public boolean isForceeParResponsable() {
        return forceeParResponsable;
    }

    public void setForceeParResponsable(boolean forceeParResponsable) {
        this.forceeParResponsable = forceeParResponsable;
    }

    public String getJustificationForcage() {
        return justificationForcage;
    }

    public void setJustificationForcage(String justificationForcage) {
        this.justificationForcage = justificationForcage;
    }
}
