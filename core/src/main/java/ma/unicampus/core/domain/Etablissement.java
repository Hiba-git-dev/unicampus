package ma.unicampus.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "etablissements")
@NamedQuery(
        name = Etablissement.FIND_BY_CODE,
        query = "SELECT e FROM Etablissement e WHERE e.code = :code"
)
public class Etablissement {

    public static final String FIND_BY_CODE = "Etablissement.findByCode";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String nom;

    @Embedded
    private Adresse adresse;

    @OneToMany(mappedBy = "etablissement")
    private List<Filiere> filieres = new ArrayList<>();

    protected Etablissement() {
    }

    public Etablissement(String code, String nom, Adresse adresse) {
        this.code = code;
        this.nom = nom;
        this.adresse = adresse;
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

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public Adresse getAdresse() {
        return adresse;
    }

    public void setAdresse(Adresse adresse) {
        this.adresse = adresse;
    }

    public List<Filiere> getFilieres() {
        return filieres;
    }
}
