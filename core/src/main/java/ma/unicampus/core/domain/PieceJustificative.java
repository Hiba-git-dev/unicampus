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
import jakarta.persistence.NamedQuery;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "pieces_justificatives")
@NamedQuery(
        name = PieceJustificative.FIND_BY_DOSSIER_ID,
        query = "SELECT p FROM PieceJustificative p WHERE p.dossier.id = :dossierId ORDER BY p.dateDepot DESC"
)
public class PieceJustificative {

    public static final String FIND_BY_DOSSIER_ID = "PieceJustificative.findByDossierId";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dossier_id", nullable = false)
    private DossierAcademique dossier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypePieceJustificative type;

    @Column(name = "nom_original", nullable = false, length = 255)
    private String nomOriginal;

    @Column(name = "nom_stocke", nullable = false, unique = true, length = 100)
    private String nomStocke;

    @Column(name = "type_mime", nullable = false, length = 100)
    private String typeMime;

    @Column(name = "taille_octets", nullable = false)
    private long tailleOctets;

    @Column(name = "chemin_relatif", nullable = false, length = 500)
    private String cheminRelatif;

    @Column(name = "date_depot", nullable = false, updatable = false)
    private Instant dateDepot;

    protected PieceJustificative() {
    }

    public PieceJustificative(DossierAcademique dossier, TypePieceJustificative type,
                              String nomOriginal, String nomStocke, String typeMime,
                              long tailleOctets, String cheminRelatif) {
        this.dossier = dossier;
        this.type = type;
        this.nomOriginal = nomOriginal;
        this.nomStocke = nomStocke;
        this.typeMime = typeMime;
        this.tailleOctets = tailleOctets;
        this.cheminRelatif = cheminRelatif;
    }

    @PrePersist
    protected void onCreate() {
        this.dateDepot = Instant.now();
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

    public TypePieceJustificative getType() {
        return type;
    }

    public String getNomOriginal() {
        return nomOriginal;
    }

    public String getNomStocke() {
        return nomStocke;
    }

    public String getTypeMime() {
        return typeMime;
    }

    public long getTailleOctets() {
        return tailleOctets;
    }

    public String getCheminRelatif() {
        return cheminRelatif;
    }

    public Instant getDateDepot() {
        return dateDepot;
    }
}
