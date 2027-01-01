package ma.unicampus.library.domain;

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
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Une copie physique d'un ouvrage, rangée dans un établissement. */
@Entity
@Table(name = "exemplaires")
public class Exemplaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ouvrage_id", nullable = false)
    private Ouvrage ouvrage;

    @Column(name = "code_barres", nullable = false, unique = true)
    private String codeBarres;

    /** Code de l'établissement du cœur : aucune table n'est partagée entre services. */
    @Column(name = "etablissement_code", nullable = false)
    private String etablissementCode;

    @Column(nullable = false)
    private String rayon;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutExemplaire statut = StatutExemplaire.DISPONIBLE;

    protected Exemplaire() {
    }

    public Exemplaire(Ouvrage ouvrage, String codeBarres, String etablissementCode, String rayon) {
        this.ouvrage = ouvrage;
        this.codeBarres = codeBarres;
        deplacer(etablissementCode, rayon);
    }

    public final void deplacer(String etablissementCode, String rayon) {
        this.etablissementCode = etablissementCode;
        this.rayon = rayon;
    }

    public void changerStatut(StatutExemplaire statut) {
        this.statut = statut;
    }

    public Long getId() {
        return id;
    }

    public Ouvrage getOuvrage() {
        return ouvrage;
    }

    public String getCodeBarres() {
        return codeBarres;
    }

    public String getEtablissementCode() {
        return etablissementCode;
    }

    public String getRayon() {
        return rayon;
    }

    public StatutExemplaire getStatut() {
        return statut;
    }
}
