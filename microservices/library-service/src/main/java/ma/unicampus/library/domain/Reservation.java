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

import java.time.Instant;
import java.time.LocalDate;

/** Réservation d'un ouvrage indisponible, servie dans l'ordre d'arrivée (F-16). */
@Entity
@Table(name = "reservations")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ouvrage_id", nullable = false)
    private Ouvrage ouvrage;

    @Column(name = "etudiant_id", nullable = false)
    private Long etudiantId;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReservation statut = StatutReservation.EN_ATTENTE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exemplaire_id")
    private Exemplaire exemplaire;

    @Column(name = "expire_le")
    private LocalDate expireLe;

    protected Reservation() {
    }

    public Reservation(Ouvrage ouvrage, Long etudiantId, Instant creeLe) {
        this.ouvrage = ouvrage;
        this.etudiantId = etudiantId;
        this.creeLe = creeLe;
    }

    public void attribuer(Exemplaire exemplaire, LocalDate expireLe) {
        this.exemplaire = exemplaire;
        this.expireLe = expireLe;
        this.statut = StatutReservation.PRETE;
    }

    public void terminer(StatutReservation statut) {
        this.statut = statut;
    }

    public Long getId() {
        return id;
    }

    public Ouvrage getOuvrage() {
        return ouvrage;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public StatutReservation getStatut() {
        return statut;
    }

    public Exemplaire getExemplaire() {
        return exemplaire;
    }

    public LocalDate getExpireLe() {
        return expireLe;
    }
}
