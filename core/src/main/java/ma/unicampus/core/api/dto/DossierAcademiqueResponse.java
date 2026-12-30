package ma.unicampus.core.api.dto;

import java.util.ArrayList;
import java.util.List;

public class DossierAcademiqueResponse {

    private Long id;
    private Long etudiantId;
    private String parcours;
    private String promotion;
    private int creditsEctsValides;
    private Long version;
    private List<DiplomeAnterieurResponse> diplomes = new ArrayList<>();
    private List<SanctionResponse> sanctions = new ArrayList<>();
    private List<PieceJustificativeResponse> pieces = new ArrayList<>();

    public DossierAcademiqueResponse() {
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

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public List<DiplomeAnterieurResponse> getDiplomes() {
        return diplomes;
    }

    public void setDiplomes(List<DiplomeAnterieurResponse> diplomes) {
        this.diplomes = diplomes;
    }

    public List<SanctionResponse> getSanctions() {
        return sanctions;
    }

    public void setSanctions(List<SanctionResponse> sanctions) {
        this.sanctions = sanctions;
    }

    public List<PieceJustificativeResponse> getPieces() {
        return pieces;
    }

    public void setPieces(List<PieceJustificativeResponse> pieces) {
        this.pieces = pieces;
    }
}
