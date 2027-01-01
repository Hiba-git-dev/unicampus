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
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDate;

@Entity
@Table(name = "sanctions")
@NamedQuery(
        name = Sanction.FIND_BY_DOSSIER_ID,
        query = "SELECT s FROM Sanction s WHERE s.dossier.id = :dossierId ORDER BY s.dateSanction DESC"
)
public class Sanction {

    public static final String FIND_BY_DOSSIER_ID = "Sanction.findByDossierId";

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
    private TypeSanction type;

    @Column(nullable = false, length = 500)
    private String motif;

    @Column(name = "date_sanction", nullable = false)
    private LocalDate dateSanction;

    @Column(name = "date_fin")
    private LocalDate dateFin;

    @Column(nullable = false)
    private boolean active = true;

    protected Sanction() {
    }

    public Sanction(DossierAcademique dossier, TypeSanction type, String motif,
                    LocalDate dateSanction, LocalDate dateFin) {
        this.dossier = dossier;
        this.type = type;
        this.motif = motif;
        this.dateSanction = dateSanction;
        this.dateFin = dateFin;
        this.active = true;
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

    public TypeSanction getType() {
        return type;
    }

    public void setType(TypeSanction type) {
        this.type = type;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public LocalDate getDateSanction() {
        return dateSanction;
    }

    public void setDateSanction(LocalDate dateSanction) {
        this.dateSanction = dateSanction;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
