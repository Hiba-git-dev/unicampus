package ma.unicampus.core.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "enseignants")
public class Enseignant extends Personne {

    public static final int VOLUME_HORAIRE_MAX_DEFAUT = 24;

    @Column(nullable = false)
    private String specialite;

    private String grade;

    @Column(name = "volume_horaire_max_hebdo", nullable = false)
    private int volumeHoraireMaxHebdo = VOLUME_HORAIRE_MAX_DEFAUT;

    protected Enseignant() {
    }

    public Enseignant(String nom, String prenom, LocalDate dateNaissance, String cin,
                      String email, String telephone, String specialite, String grade) {
        setNom(nom);
        setPrenom(prenom);
        setDateNaissance(dateNaissance);
        setCin(cin);
        setEmail(email);
        setTelephone(telephone);
        this.specialite = specialite;
        this.grade = grade;
        this.volumeHoraireMaxHebdo = VOLUME_HORAIRE_MAX_DEFAUT;
    }

    public String getSpecialite() {
        return specialite;
    }

    public void setSpecialite(String specialite) {
        this.specialite = specialite;
    }

    public String getGrade() {
        return grade;
    }

    public void setGrade(String grade) {
        this.grade = grade;
    }

    public int getVolumeHoraireMaxHebdo() {
        return volumeHoraireMaxHebdo;
    }

    public void setVolumeHoraireMaxHebdo(int volumeHoraireMaxHebdo) {
        this.volumeHoraireMaxHebdo = volumeHoraireMaxHebdo;
    }
}
