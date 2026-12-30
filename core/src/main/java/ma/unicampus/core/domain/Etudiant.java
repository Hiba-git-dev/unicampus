package ma.unicampus.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "etudiants")
public class Etudiant extends Personne {

    @Column(nullable = false, unique = true)
    private String cne;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filiere_id", nullable = false)
    private Filiere filiere;

    @Column(nullable = false)
    private boolean boursier;

    @Column(nullable = false)
    private boolean archive;

    protected Etudiant() {
    }

    public Etudiant(String nom, String prenom, LocalDate dateNaissance, String cin,
                    String email, String telephone, String cne, Filiere filiere, boolean boursier) {
        setNom(nom);
        setPrenom(prenom);
        setDateNaissance(dateNaissance);
        setCin(cin);
        setEmail(email);
        setTelephone(telephone);
        this.cne = cne;
        this.filiere = filiere;
        this.boursier = boursier;
    }

    public String getCne() {
        return cne;
    }

    public void setCne(String cne) {
        this.cne = cne;
    }

    public Filiere getFiliere() {
        return filiere;
    }

    public void setFiliere(Filiere filiere) {
        this.filiere = filiere;
    }

    public boolean isBoursier() {
        return boursier;
    }

    public void setBoursier(boolean boursier) {
        this.boursier = boursier;
    }

    public boolean isArchive() {
        return archive;
    }

    public void setArchive(boolean archive) {
        this.archive = archive;
    }
}
