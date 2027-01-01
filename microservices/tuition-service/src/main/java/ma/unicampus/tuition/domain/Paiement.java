package ma.unicampus.tuition.domain;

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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "paiements")
public class Paiement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "facture_id", nullable = false)
    private Facture facture;

    @Column(nullable = false)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ModePaiement mode;

    @Column(nullable = false)
    private String reference;

    @Column(name = "paye_le", nullable = false)
    private Instant payeLe;

    protected Paiement() {
    }

    Paiement(Facture facture, BigDecimal montant, ModePaiement mode, String reference, Instant payeLe) {
        this.facture = facture;
        this.montant = montant;
        this.mode = mode;
        this.reference = reference;
        this.payeLe = payeLe;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public ModePaiement getMode() {
        return mode;
    }

    public String getReference() {
        return reference;
    }

    public Instant getPayeLe() {
        return payeLe;
    }
}
