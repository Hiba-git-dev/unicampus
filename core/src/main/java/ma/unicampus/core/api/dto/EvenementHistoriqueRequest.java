package ma.unicampus.core.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.unicampus.core.domain.TypeEvenementHistorique;

import java.time.Instant;

public class EvenementHistoriqueRequest {

    @NotNull
    private TypeEvenementHistorique type;

    @NotBlank
    @Size(max = 150)
    private String titre;

    @Size(max = 1000)
    private String description;

    private Instant dateEvenement;

    @Size(max = 100)
    private String referenceSource;

    public EvenementHistoriqueRequest() {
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
