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

import java.time.LocalDateTime;

@Entity
@Table(name = "examens")
@NamedQueries({
        @NamedQuery(
                name = Examen.COUNT_CONFLITS_SALLE,
                query = "SELECT COUNT(e) FROM Examen e WHERE e.salle.id = :salleId "
                        + "AND e.dateDebut < :fin AND e.dateFin > :debut"
        ),
        @NamedQuery(
                name = Examen.COUNT_CONFLITS_SURVEILLANT,
                query = "SELECT COUNT(e) FROM Examen e WHERE e.surveillant.id = :surveillantId "
                        + "AND e.dateDebut < :fin AND e.dateFin > :debut"
        ),
        @NamedQuery(
                name = Examen.FIND_BY_MODULE,
                query = "SELECT e FROM Examen e WHERE e.module.id = :moduleId ORDER BY e.dateDebut ASC"
        )
})
public class Examen {

    public static final String COUNT_CONFLITS_SALLE = "Examen.countConflitsSalle";
    public static final String COUNT_CONFLITS_SURVEILLANT = "Examen.countConflitsSurveillant";
    public static final String FIND_BY_MODULE = "Examen.findByModule";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private Module module;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SessionExamen session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "salle_id", nullable = false)
    private Salle salle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "surveillant_id", nullable = false)
    private Enseignant surveillant;

    @Column(name = "date_debut", nullable = false)
    private LocalDateTime dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDateTime dateFin;

    protected Examen() {
    }

    public Examen(Module module, SessionExamen session, Salle salle,
                  Enseignant surveillant, LocalDateTime dateDebut, LocalDateTime dateFin) {
        this.module = module;
        this.session = session;
        this.salle = salle;
        this.surveillant = surveillant;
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

    public SessionExamen getSession() {
        return session;
    }

    public Salle getSalle() {
        return salle;
    }

    public Enseignant getSurveillant() {
        return surveillant;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }
}
