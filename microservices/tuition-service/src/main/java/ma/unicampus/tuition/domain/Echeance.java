package ma.unicampus.tuition.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "echeances")
public class Echeance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "facture_id", nullable = false)
    private Facture facture;

    @Column(nullable = false)
    private int rang;

    @Column(name = "date_echeance", nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private BigDecimal montant;

    /** Vrai quand l'étudiant a été prévenu de l'impayé. */
    @Column(nullable = false)
    private boolean signalee;

    protected Echeance() {
    }

    Echeance(Facture facture, int rang, LocalDate date, BigDecimal montant) {
        this.facture = facture;
        this.rang = rang;
        this.date = date;
        this.montant = montant;
    }

    public void signaler() {
        this.signalee = true;
    }

    public int getRang() {
        return rang;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public boolean isSignalee() {
        return signalee;
    }
}
