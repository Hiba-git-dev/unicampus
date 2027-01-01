package ma.unicampus.core.api.dto;

import ma.unicampus.core.domain.TypeEvenementHistorique;

import java.time.Instant;

public class EvenementHistoriqueResponse {

    private Long id;
    private Long etudiantId;
    private TypeEvenementHistorique type;
    private String titre;
    private String description;
    private Instant dateEvenement;
    private String referenceSource;

    public EvenementHistoriqueResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEtudiantId() {
        return etudiantId;
    }

    public void setEtudiantId(Long etudiantId) {
        this.etudiantId = etudiantId;
    }

    public TypeEvenementHistorique getType() {
        return type;
    }

    public void setType(TypeEvenementHistorique type) {
        this.type = type;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getDateEvenement() {
        return dateEvenement;
    }

    public void setDateEvenement(Instant dateEvenement) {
        this.dateEvenement = dateEvenement;
    }

    public String getReferenceSource() {
        return referenceSource;
    }

    public void setReferenceSource(String referenceSource) {
        this.referenceSource = referenceSource;
    }
}
