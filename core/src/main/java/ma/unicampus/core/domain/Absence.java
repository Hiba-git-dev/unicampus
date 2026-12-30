package ma.unicampus.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "absences")
@NamedQuery(
        name = Absence.COUNT_BY_ETUDIANT_AND_MODULE,
        query = "SELECT COUNT(a) FROM Absence a WHERE a.etudiant.id = :etudiantId "
                + "AND a.seance.module.id = :moduleId AND a.justifiee = false"
)
public class Absence {

    public static final String COUNT_BY_ETUDIANT_AND_MODULE = "Absence.countByEtudiantAndModule";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seance_id", nullable = false)
    private Seance seance;

    @Column(nullable = false)
    private boolean justifiee;

    @Column(length = 500)
    private String motif;

    protected Absence() {
    }

    public Absence(Etudiant etudiant, Seance seance, boolean justifiee, String motif) {
        this.etudiant = etudiant;
        this.seance = seance;
        this.justifiee = justifiee;
        this.motif = motif;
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

    public Seance getSeance() {
        return seance;
    }

    public boolean isJustifiee() {
        return justifiee;
    }

    public void setJustifiee(boolean justifiee) {
        this.justifiee = justifiee;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }
}
