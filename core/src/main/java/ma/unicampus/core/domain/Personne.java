package ma.unicampus.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "personnes")
@Inheritance(strategy = InheritanceType.JOINED)
@NamedQueries({
        @NamedQuery(
                name = Personne.COUNT_BY_CIN,
                query = "SELECT COUNT(p) FROM Personne p WHERE p.cin = :cin"
        ),
        @NamedQuery(
                name = Personne.COUNT_BY_CIN_EXCLUDING_ID,
                query = "SELECT COUNT(p) FROM Personne p WHERE p.cin = :cin AND p.id <> :id"
        ),
        @NamedQuery(
                name = Personne.COUNT_BY_EMAIL,
                query = "SELECT COUNT(p) FROM Personne p WHERE p.email = :email"
        ),
        @NamedQuery(
                name = Personne.COUNT_BY_EMAIL_EXCLUDING_ID,
                query = "SELECT COUNT(p) FROM Personne p WHERE p.email = :email AND p.id <> :id"
        )
})
public abstract class Personne {

    public static final String COUNT_BY_CIN = "Personne.countByCin";
    public static final String COUNT_BY_CIN_EXCLUDING_ID = "Personne.countByCinExcludingId";
    public static final String COUNT_BY_EMAIL = "Personne.countByEmail";
    public static final String COUNT_BY_EMAIL_EXCLUDING_ID = "Personne.countByEmailExcludingId";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String prenom;

    @Column(name = "date_naissance")
    private LocalDate dateNaissance;

    @Column(nullable = false, unique = true)
    private String cin;

    @Column(nullable = false, unique = true)
    private String email;

    private String telephone;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Instant dateCreation;

    @Column(name = "date_modification")
    private Instant dateModification;

    protected Personne() {
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.dateCreation = now;
        this.dateModification = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.dateModification = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getDateCreation() {
        return dateCreation;
    }

    public Instant getDateModification() {
        return dateModification;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public void setDateNaissance(LocalDate dateNaissance) {
        this.dateNaissance = dateNaissance;
    }

    public String getCin() {
        return cin;
    }

    public void setCin(String cin) {
        this.cin = cin;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }
}
