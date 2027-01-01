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

import java.time.LocalDate;

@Entity
@Table(name = "delegations_notes")
@NamedQuery(
        name = DelegationNote.COUNT_ACTIVE,
        query = "SELECT COUNT(d) FROM DelegationNote d WHERE d.module.id = :moduleId "
                + "AND d.delegant = d.module.responsable AND d.delegue.id = :delegueId AND :dateJour BETWEEN d.dateDebut AND d.dateFin"
)
public class DelegationNote {

    public static final String COUNT_ACTIVE = "DelegationNote.countActive";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private Module module;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delegant_id", nullable = false)
    private Enseignant delegant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "delegue_id", nullable = false)
    private Enseignant delegue;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    protected DelegationNote() {
    }

    public DelegationNote(Module module, Enseignant delegant, Enseignant delegue,
                          LocalDate dateDebut, LocalDate dateFin) {
        this.module = module;
        this.delegant = delegant;
        this.delegue = delegue;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public Module getModule() {
        return module;
    }

    public Enseignant getDelegant() {
        return delegant;
    }

    public Enseignant getDelegue() {
        return delegue;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }
}
