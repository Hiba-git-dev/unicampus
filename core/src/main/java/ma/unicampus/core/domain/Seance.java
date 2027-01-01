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
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Duration;
import java.time.LocalDateTime;

@Entity
@Table(name = "seances")
@NamedQueries({
        @NamedQuery(
                name = Seance.COUNT_CONFLITS_SALLE,
                query = "SELECT COUNT(s) FROM Seance s WHERE s.salle.id = :salleId "
                        + "AND s.dateDebut < :fin AND s.dateFin > :debut"
        ),
        @NamedQuery(
                name = Seance.COUNT_CONFLITS_ENSEIGNANT,
                query = "SELECT COUNT(s) FROM Seance s WHERE s.enseignant.id = :enseignantId "
                        + "AND s.dateDebut < :fin AND s.dateFin > :debut"
        ),
        @NamedQuery(
                name = Seance.COUNT_CONFLITS_GROUPE,
                query = "SELECT COUNT(s) FROM Seance s WHERE s.groupe.id = :groupeId "
                        + "AND s.dateDebut < :fin AND s.dateFin > :debut"
        ),
        @NamedQuery(
                name = Seance.FIND_BY_ENSEIGNANT_PERIODE,
                query = "SELECT s FROM Seance s WHERE s.enseignant.id = :enseignantId "
                        + "AND s.dateDebut >= :debut AND s.dateDebut < :fin"
        ),
        @NamedQuery(
                name = Seance.COUNT_BY_MODULE,
                query = "SELECT COUNT(s) FROM Seance s WHERE s.module.id = :moduleId"
        ),
        @NamedQuery(
                name = Seance.FIND_BY_GROUPE,
                query = "SELECT s FROM Seance s WHERE s.groupe.id = :groupeId ORDER BY s.dateDebut ASC"
        )
})
public class Seance {

    public static final String COUNT_CONFLITS_SALLE = "Seance.countConflitsSalle";
    public static final String COUNT_CONFLITS_ENSEIGNANT = "Seance.countConflitsEnseignant";
    public static final String COUNT_CONFLITS_GROUPE = "Seance.countConflitsGroupe";
    public static final String FIND_BY_ENSEIGNANT_PERIODE = "Seance.findByEnseignantPeriode";
    public static final String COUNT_BY_MODULE = "Seance.countByModule";
    public static final String FIND_BY_GROUPE = "Seance.findByGroupe";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private Module module;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enseignant_id", nullable = false)
    private Enseignant enseignant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "groupe_id", nullable = false)
    private Groupe groupe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "salle_id", nullable = false)
    private Salle salle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeSeance type;

    @Column(name = "date_debut", nullable = false)
    private LocalDateTime dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDateTime dateFin;

    protected Seance() {
    }

    public Seance(Module module, Enseignant enseignant, Groupe groupe, Salle salle,
                  TypeSeance type, LocalDateTime dateDebut, LocalDateTime dateFin) {
        this.module = module;
        this.enseignant = enseignant;
        this.groupe = groupe;
        this.salle = salle;
        this.type = type;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
    }

    public long getDureeMinutes() {
        return Duration.between(dateDebut, dateFin).toMinutes();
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

    public Enseignant getEnseignant() {
        return enseignant;
    }

    public Groupe getGroupe() {
        return groupe;
    }

    public Salle getSalle() {
        return salle;
    }

    public TypeSeance getType() {
        return type;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }
}
