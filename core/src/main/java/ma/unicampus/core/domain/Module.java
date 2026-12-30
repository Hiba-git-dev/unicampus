package ma.unicampus.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "modules")
@NamedQueries({
        @NamedQuery(
                name = Module.FIND_BY_SEMESTRE,
                query = "SELECT m FROM Module m WHERE m.semestre.id = :semestreId ORDER BY m.code ASC"
        ),
        @NamedQuery(
                name = Module.FIND_ALL,
                query = "SELECT m FROM Module m ORDER BY m.code ASC"
        )
})
public class Module {

    public static final String FIND_BY_SEMESTRE = "Module.findBySemestre";
    public static final String FIND_ALL = "Module.findAll";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String intitule;

    @Column(name = "credits_ects", nullable = false)
    private int creditsEcts;

    @Column(nullable = false)
    private double coefficient = 1.0;

    @Column(nullable = false)
    private boolean optionnel;

    @Column(name = "capacite_max", nullable = false)
    private int capaciteMax;

    @Column(name = "places_occupees", nullable = false)
    private int placesOccupees;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semestre_id", nullable = false)
    private Semestre semestre;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsable_id")
    private Enseignant responsable;

    @ManyToMany
    @JoinTable(
            name = "module_prerequis",
            joinColumns = @JoinColumn(name = "module_id"),
            inverseJoinColumns = @JoinColumn(name = "prerequis_id")
    )
    private Set<Module> prerequis = new HashSet<>();

    protected Module() {
    }

    public Module(String code, String intitule, int creditsEcts, double coefficient,
                  boolean optionnel, int capaciteMax, Semestre semestre, Enseignant responsable) {
        this.code = code;
        this.intitule = intitule;
        this.creditsEcts = creditsEcts;
        this.coefficient = coefficient;
        this.optionnel = optionnel;
        this.capaciteMax = capaciteMax;
        this.placesOccupees = 0;
        this.semestre = semestre;
        this.responsable = responsable;
    }

    public boolean aDesPlacesDisponibles() {
        return placesOccupees < capaciteMax;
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

    public String getIntitule() {
        return intitule;
    }

    public int getCreditsEcts() {
        return creditsEcts;
    }

    public double getCoefficient() {
        return coefficient;
    }

    public boolean isOptionnel() {
        return optionnel;
    }

    public int getCapaciteMax() {
        return capaciteMax;
    }

    public int getPlacesOccupees() {
        return placesOccupees;
    }

    public void setPlacesOccupees(int placesOccupees) {
        this.placesOccupees = placesOccupees;
    }

    public Semestre getSemestre() {
        return semestre;
    }

    public Enseignant getResponsable() {
        return responsable;
    }

    public void setResponsable(Enseignant responsable) {
        this.responsable = responsable;
    }

    public Set<Module> getPrerequis() {
        return prerequis;
    }
}
