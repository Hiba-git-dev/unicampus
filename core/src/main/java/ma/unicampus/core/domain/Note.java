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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(
        name = "notes",
        uniqueConstraints = @UniqueConstraint(columnNames = {"etudiant_id", "module_id", "session"})
)
@NamedQueries({
        @NamedQuery(
                name = Note.FIND_BY_ETUDIANT_AND_SEMESTRE,
                query = "SELECT n FROM Note n WHERE n.etudiant.id = :etudiantId "
                        + "AND n.module.semestre.id = :semestreId ORDER BY n.module.code ASC"
        ),
        @NamedQuery(
                name = Note.FIND_BY_ETUDIANT_AND_MODULE,
                query = "SELECT n FROM Note n WHERE n.etudiant.id = :etudiantId "
                        + "AND n.module.id = :moduleId"
        )
})
public class Note {

    public static final String FIND_BY_ETUDIANT_AND_SEMESTRE = "Note.findByEtudiantAndSemestre";
    public static final String FIND_BY_ETUDIANT_AND_MODULE = "Note.findByEtudiantAndModule";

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
    private SessionExamen session;

    @Column(nullable = false)
    private double valeur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "saisie_par_id")
    private Enseignant saisiePar;

    @Column(nullable = false)
    private boolean validee;

    @Column(name = "date_saisie", nullable = false)
    private Instant dateSaisie;

    protected Note() {
    }

    public Note(Etudiant etudiant, Module module, SessionExamen session, double valeur, Enseignant saisiePar) {
        this.etudiant = etudiant;
        this.module = module;
        this.session = session;
        this.valeur = valeur;
        this.saisiePar = saisiePar;
    }

    @PrePersist
    @PreUpdate
    protected void touchDate() {
        this.dateSaisie = Instant.now();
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

    public SessionExamen getSession() {
        return session;
    }

    public double getValeur() {
        return valeur;
    }

    public void setValeur(double valeur) {
        this.valeur = valeur;
    }

    public Enseignant getSaisiePar() {
        return saisiePar;
    }

    public void setSaisiePar(Enseignant saisiePar) {
        this.saisiePar = saisiePar;
    }

    public boolean isValidee() {
        return validee;
    }

    public void setValidee(boolean validee) {
        this.validee = validee;
    }

    public Instant getDateSaisie() {
        return dateSaisie;
    }
}
