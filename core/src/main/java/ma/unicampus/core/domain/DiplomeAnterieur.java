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
@Table(name = "diplomes_anterieurs")
@NamedQuery(
        name = DiplomeAnterieur.FIND_BY_DOSSIER_ID,
        query = "SELECT d FROM DiplomeAnterieur d WHERE d.dossier.id = :dossierId ORDER BY d.anneeObtention DESC"
)
public class DiplomeAnterieur {

    public static final String FIND_BY_DOSSIER_ID = "DiplomeAnterieur.findByDossierId";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dossier_id", nullable = false)
    private DossierAcademique dossier;

    @Column(nullable = false)
    private String intitule;

    @Column(name = "etablissement_origine", nullable = false)
    private String etablissementOrigine;

    @Column(name = "annee_obtention", nullable = false)
    private int anneeObtention;

    private String mention;

    protected DiplomeAnterieur() {
    }

    public DiplomeAnterieur(DossierAcademique dossier, String intitule, String etablissementOrigine,
                            int anneeObtention, String mention) {
        this.dossier = dossier;
        this.intitule = intitule;
        this.etablissementOrigine = etablissementOrigine;
        this.anneeObtention = anneeObtention;
        this.mention = mention;
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public DossierAcademique getDossier() {
        return dossier;
    }

    public String getIntitule() {
        return intitule;
    }

    public void setIntitule(String intitule) {
        this.intitule = intitule;
    }

    public String getEtablissementOrigine() {
        return etablissementOrigine;
    }

    public void setEtablissementOrigine(String etablissementOrigine) {
        this.etablissementOrigine = etablissementOrigine;
    }

    public int getAnneeObtention() {
        return anneeObtention;
    }

    public void setAnneeObtention(int anneeObtention) {
        this.anneeObtention = anneeObtention;
    }

    public String getMention() {
        return mention;
    }

    public void setMention(String mention) {
        this.mention = mention;
    }
}
