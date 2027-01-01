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
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "evenements_historiques")
@NamedQueries({
        @NamedQuery(
                name = EvenementHistorique.FIND_BY_ETUDIANT_ID,
                query = "SELECT e FROM EvenementHistorique e WHERE e.etudiant.id = :etudiantId ORDER BY e.dateEvenement DESC"
        ),
        @NamedQuery(
                name = EvenementHistorique.FIND_BY_ETUDIANT_ID_AND_TYPE,
                query = "SELECT e FROM EvenementHistorique e WHERE e.etudiant.id = :etudiantId AND e.type = :type ORDER BY e.dateEvenement DESC"
        )
})
public class EvenementHistorique {

    public static final String FIND_BY_ETUDIANT_ID = "EvenementHistorique.findByEtudiantId";
    public static final String FIND_BY_ETUDIANT_ID_AND_TYPE = "EvenementHistorique.findByEtudiantIdAndType";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeEvenementHistorique type;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(length = 1000)
    private String description;

    @Column(name = "date_evenement", nullable = false)
    private Instant dateEvenement;

    @Column(name = "reference_source", length = 100)
    private String referenceSource;

    protected EvenementHistorique() {
    }

    public EvenementHistorique(Etudiant etudiant, TypeEvenementHistorique type, String titre,
                               String description, Instant dateEvenement, String referenceSource) {
        this.etudiant = etudiant;
        this.type = type;
        this.titre = titre;
        this.description = description;
        this.dateEvenement = dateEvenement;
        this.referenceSource = referenceSource;
    }

    @PrePersist
    protected void onCreate() {
        if (this.dateEvenement == null) {
            this.dateEvenement = Instant.now();
        }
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

    public TypeEvenementHistorique getType() {
        return type;
    }

    public String getTitre() {
        return titre;
    }

    public String getDescription() {
        return description;
    }

    public Instant getDateEvenement() {
        return dateEvenement;
    }

    public String getReferenceSource() {
        return referenceSource;
    }
}
