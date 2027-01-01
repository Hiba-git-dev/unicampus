package ma.unicampus.core.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DossierAcademiqueRequest {

    @NotBlank
    @Size(max = 200)
    private String parcours;

    @NotBlank
    @Size(max = 20)
    private String promotion;

    @Min(0)
    private int creditsEctsValides;

    public DossierAcademiqueRequest() {
    }

    public String getParcours() {
        return parcours;
    }

    public void setParcours(String parcours) {
        this.parcours = parcours;
    }

    public String getPromotion() {
        return promotion;
    }

    public void setPromotion(String promotion) {
        this.promotion = promotion;
    }

    public int getCreditsEctsValides() {
        return creditsEctsValides;
    }

    public void setCreditsEctsValides(int creditsEctsValides) {
        this.creditsEctsValides = creditsEctsValides;
    }
}
