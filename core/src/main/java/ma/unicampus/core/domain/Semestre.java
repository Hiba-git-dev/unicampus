package ma.unicampus.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.time.LocalDate;

@Entity
@Table(name = "semestres")
@NamedQueries({
        @NamedQuery(
                name = Semestre.FIND_BY_FILIERE,
                query = "SELECT s FROM Semestre s WHERE s.filiere.id = :filiereId ORDER BY s.numero ASC"
        ),
        @NamedQuery(
                name = Semestre.FIND_INSCRIPTIONS_ECHUES_ENTRE,
                query = "SELECT s FROM Semestre s WHERE s.dateEcheanceInscription BETWEEN :debut AND :fin"
        )
})
public class Semestre {

    public static final String FIND_BY_FILIERE = "Semestre.findByFiliere";
    public static final String FIND_INSCRIPTIONS_ECHUES_ENTRE = "Semestre.findInscriptionsEchuesEntre";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private int numero;

    @Column(name = "annee_universitaire", nullable = false, length = 20)
    private String anneeUniversitaire;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(name = "date_echeance_inscription")
    private LocalDate dateEcheanceInscription;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filiere_id", nullable = false)
    private Filiere filiere;

    protected Semestre() {
    }

    public Semestre(String code, int numero, String anneeUniversitaire,
                    LocalDate dateDebut, LocalDate dateFin,
                    LocalDate dateEcheanceInscription, Filiere filiere) {
        this.code = code;
        this.numero = numero;
        this.anneeUniversitaire = anneeUniversitaire;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.dateEcheanceInscription = dateEcheanceInscription;
        this.filiere = filiere;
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

    public int getNumero() {
        return numero;
    }

    public String getAnneeUniversitaire() {
        return anneeUniversitaire;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public LocalDate getDateEcheanceInscription() {
        return dateEcheanceInscription;
    }

    public Filiere getFiliere() {
        return filiere;
    }
}
