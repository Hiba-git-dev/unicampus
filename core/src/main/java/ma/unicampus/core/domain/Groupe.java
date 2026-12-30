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
@Table(name = "groupes")
@NamedQuery(
        name = Groupe.FIND_BY_SEMESTRE,
        query = "SELECT g FROM Groupe g WHERE g.semestre.id = :semestreId ORDER BY g.code ASC"
)
public class Groupe {

    public static final String FIND_BY_SEMESTRE = "Groupe.findBySemestre";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String libelle;

    @Column(nullable = false)
    private int capacite;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semestre_id", nullable = false)
    private Semestre semestre;

    protected Groupe() {
    }

    public Groupe(String code, String libelle, int capacite, Semestre semestre) {
        this.code = code;
        this.libelle = libelle;
        this.capacite = capacite;
        this.semestre = semestre;
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public String getCode() {
        return code;
    }

    public String getLibelle() {
        return libelle;
    }

    public int getCapacite() {
        return capacite;
    }

    public Semestre getSemestre() {
        return semestre;
    }
}
