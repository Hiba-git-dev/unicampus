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
import jakarta.persistence.NamedQuery;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(
        name = "deliberations",
        uniqueConstraints = @UniqueConstraint(columnNames = {"etudiant_id", "semestre_id"})
)
@NamedQuery(
        name = Deliberation.FIND_BY_ETUDIANT,
        query = "SELECT d FROM Deliberation d WHERE d.etudiant.id = :etudiantId ORDER BY d.dateDeliberation DESC"
)
public class Deliberation {

    public static final String FIND_BY_ETUDIANT = "Deliberation.findByEtudiant";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semestre_id", nullable = false)
    private Semestre semestre;

    @Column(name = "moyenne_generale", nullable = false)
    private double moyenneGenerale;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DecisionDeliberation decision;

    @Column(name = "date_deliberation", nullable = false)
    private Instant dateDeliberation;

    protected Deliberation() {
    }

    public Deliberation(Etudiant etudiant, Semestre semestre, double moyenneGenerale,
                        DecisionDeliberation decision, Instant dateDeliberation) {
        this.etudiant = etudiant;
        this.semestre = semestre;
        this.moyenneGenerale = moyenneGenerale;
        this.decision = decision;
        this.dateDeliberation = dateDeliberation;
    }

    @PrePersist
    protected void onCreate() {
        if (this.dateDeliberation == null) {
            this.dateDeliberation = Instant.now();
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

    public Semestre getSemestre() {
        return semestre;
    }

    public double getMoyenneGenerale() {
        return moyenneGenerale;
    }

    public DecisionDeliberation getDecision() {
        return decision;
    }

    public Instant getDateDeliberation() {
        return dateDeliberation;
    }
}
