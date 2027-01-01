package ma.unicampus.library.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Prêt d'un exemplaire à un étudiant (F-16). dateRetour vide = prêt en cours. */
@Entity
@Table(name = "prets")
public class Pret {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exemplaire_id", nullable = false)
    private Exemplaire exemplaire;

    @Column(name = "etudiant_id", nullable = false)
    private Long etudiantId;

    @Column(name = "date_emprunt", nullable = false)
    private LocalDate dateEmprunt;

    @Column(name = "date_echeance", nullable = false)
    private LocalDate dateEcheance;

    @Column(name = "date_retour")
    private LocalDate dateRetour;

    /** Vrai quand l'étudiant a réglé ce retard à la bibliothèque. */
    @Column(nullable = false)
    private boolean regularise;

    /** 0 : aucune alerte, 1 : retard signalé, 2 : suspension signalée. */
    @Column(name = "niveau_alerte", nullable = false)
    private int niveauAlerte;

    protected Pret() {
    }

    public Pret(Exemplaire exemplaire, Long etudiantId, LocalDate dateEmprunt, LocalDate dateEcheance) {
        this.exemplaire = exemplaire;
        this.etudiantId = etudiantId;
        this.dateEmprunt = dateEmprunt;
        this.dateEcheance = dateEcheance;
    }

    public void retourner(LocalDate date) {
        this.dateRetour = date;
    }

    public void regulariser() {
        this.regularise = true;
    }

    public void alerter(int niveau) {
        this.niveauAlerte = niveau;
    }

    /** Jours après l'échéance, arrêtés à la date de retour si le livre est rendu. */
    public long joursRetard(LocalDate aujourdhui) {
        LocalDate fin = dateRetour != null ? dateRetour : aujourdhui;
        return Math.max(0, ChronoUnit.DAYS.between(dateEcheance, fin));
    }

    public boolean enCours() {
        return dateRetour == null;
    }

    public Long getId() {
        return id;
    }

    public Exemplaire getExemplaire() {
        return exemplaire;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public LocalDate getDateEmprunt() {
        return dateEmprunt;
    }

    public LocalDate getDateEcheance() {
        return dateEcheance;
    }

    public LocalDate getDateRetour() {
        return dateRetour;
    }

    public boolean isRegularise() {
        return regularise;
    }

    public int getNiveauAlerte() {
        return niveauAlerte;
    }
}
