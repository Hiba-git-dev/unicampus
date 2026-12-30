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
@Table(name = "liste_attente")
@NamedQueries({
        @NamedQuery(
                name = EntreeListeAttente.FIND_PREMIER_EN_ATTENTE,
                query = "SELECT l FROM EntreeListeAttente l WHERE l.module.id = :moduleId "
                        + "AND l.statut = ma.unicampus.core.domain.StatutListeAttente.EN_ATTENTE "
                        + "ORDER BY l.dateInscription ASC, l.id ASC"
        ),
        @NamedQuery(
                name = EntreeListeAttente.FIND_PROPOSITIONS_EXPIREES,
                query = "SELECT l FROM EntreeListeAttente l "
                        + "WHERE l.statut = ma.unicampus.core.domain.StatutListeAttente.PROPOSEE "
                        + "AND l.dateExpiration < :maintenant"
        )
})
public class EntreeListeAttente {

    public static final String FIND_PREMIER_EN_ATTENTE = "EntreeListeAttente.findPremierEnAttente";
    public static final String FIND_PROPOSITIONS_EXPIREES = "EntreeListeAttente.findPropositionsExpirees";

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
    private StatutListeAttente statut = StatutListeAttente.EN_ATTENTE;

    @Column(name = "date_inscription", nullable = false)
    private Instant dateInscription;

    @Column(name = "date_proposition")
    private Instant dateProposition;

    @Column(name = "date_expiration")
    private Instant dateExpiration;

    protected EntreeListeAttente() {
    }

    public EntreeListeAttente(Etudiant etudiant, Module module, Instant dateInscription) {
        this.etudiant = etudiant;
        this.module = module;
        this.dateInscription = dateInscription;
        this.statut = StatutListeAttente.EN_ATTENTE;
    }

    @PrePersist
    protected void onCreate() {
        if (this.dateInscription == null) {
            this.dateInscription = Instant.now();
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

    public Module getModule() {
        return module;
    }

    public StatutListeAttente getStatut() {
        return statut;
    }

    public void setStatut(StatutListeAttente statut) {
        this.statut = statut;
    }

    public Instant getDateInscription() {
        return dateInscription;
    }

    public Instant getDateProposition() {
        return dateProposition;
    }

    public void setDateProposition(Instant dateProposition) {
        this.dateProposition = dateProposition;
    }

    public Instant getDateExpiration() {
        return dateExpiration;
    }

    public void setDateExpiration(Instant dateExpiration) {
        this.dateExpiration = dateExpiration;
    }
}
