package ma.unicampus.tuition.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Facture annuelle d'un étudiant (F-22), son échéancier et ses paiements (F-24). */
@Entity
@Table(name = "factures")
public class Facture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(name = "etudiant_id", nullable = false)
    private Long etudiantId;

    @Column(nullable = false)
    private String cne;

    @Column(name = "filiere_code", nullable = false)
    private String filiereCode;

    @Column(name = "etablissement_code", nullable = false)
    private String etablissementCode;

    /** Année de début : 2026 pour 2026-2027. */
    @Column(nullable = false)
    private int annee;

    @Column(name = "montant_brut", nullable = false)
    private BigDecimal montantBrut;

    @Column(nullable = false)
    private BigDecimal reduction = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutFacture statut = StatutFacture.EN_ATTENTE_MINISTERE;

    @Column(name = "date_creation", nullable = false)
    private LocalDate dateCreation;

    @OneToMany(mappedBy = "facture", cascade = CascadeType.ALL)
    @OrderBy("rang")
    private List<Echeance> echeances = new ArrayList<>();

    @OneToMany(mappedBy = "facture", cascade = CascadeType.ALL)
    @OrderBy("payeLe")
    private List<Paiement> paiements = new ArrayList<>();

    protected Facture() {
    }

    public Facture(Long etudiantId, String cne, String filiereCode, String etablissementCode, int annee,
                   BigDecimal montantBrut, LocalDate dateCreation) {
        this.etudiantId = etudiantId;
        this.cne = cne;
        this.filiereCode = filiereCode;
        this.etablissementCode = etablissementCode;
        this.annee = annee;
        this.montantBrut = montantBrut;
        this.dateCreation = dateCreation;
    }

    /** Fixe la réduction et crée l'échéancier. La dernière échéance absorbe l'arrondi. */
    public void emettre(BigDecimal reduction, LocalDate premiereEcheance, int nombre, int moisEntre) {
        if (statut != StatutFacture.EN_ATTENTE_MINISTERE) {
            throw new IllegalStateException("Facture déjà émise.");
        }
        this.reduction = reduction;
        BigDecimal net = getMontantNet();
        if (net.signum() == 0) {
            statut = StatutFacture.PAYEE;
            return;
        }
        BigDecimal part = net.divide(BigDecimal.valueOf(nombre), 2, RoundingMode.DOWN);
        for (int i = 0; i < nombre; i++) {
            BigDecimal montant = i < nombre - 1 ? part : net.subtract(part.multiply(BigDecimal.valueOf(nombre - 1L)));
            echeances.add(new Echeance(this, i + 1, premiereEcheance.plusMonths((long) i * moisEntre), montant));
        }
        statut = StatutFacture.EMISE;
    }

    public void payer(BigDecimal montant, ModePaiement mode, String reference, Instant date) {
        paiements.add(new Paiement(this, montant, mode, reference, date));
        statut = getReste().signum() == 0 ? StatutFacture.PAYEE : StatutFacture.PARTIELLEMENT_PAYEE;
    }

    /** Les paiements couvrent les échéances dans l'ordre ; renvoie ce qui manque pour celle-ci. */
    public BigDecimal resteSur(Echeance echeance) {
        BigDecimal cumul = echeances.stream().filter(e -> e.getRang() <= echeance.getRang())
                .map(Echeance::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
        return cumul.subtract(getPaye()).max(BigDecimal.ZERO).min(echeance.getMontant());
    }

    public List<Echeance> impayees(LocalDate aujourdhui) {
        return echeances.stream()
                .filter(e -> e.getDate().isBefore(aujourdhui) && resteSur(e).signum() > 0)
                .toList();
    }

    public String getNumero() {
        return "F-%d-%06d".formatted(annee, id);
    }

    public BigDecimal getMontantNet() {
        return montantBrut.subtract(reduction);
    }

    public BigDecimal getPaye() {
        return paiements.stream().map(Paiement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getReste() {
        return getMontantNet().subtract(getPaye());
    }

    public Long getId() {
        return id;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public String getCne() {
        return cne;
    }

    public String getFiliereCode() {
        return filiereCode;
    }

    public String getEtablissementCode() {
        return etablissementCode;
    }

    public int getAnnee() {
        return annee;
    }

    public BigDecimal getMontantBrut() {
        return montantBrut;
    }

    public BigDecimal getReduction() {
        return reduction;
    }

    public StatutFacture getStatut() {
        return statut;
    }

    public LocalDate getDateCreation() {
        return dateCreation;
    }

    public List<Echeance> getEcheances() {
        return echeances;
    }

    public List<Paiement> getPaiements() {
        return paiements;
    }
}
