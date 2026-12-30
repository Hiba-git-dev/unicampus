package ma.unicampus.core.api.dto;

import ma.unicampus.core.domain.TypePieceJustificative;

import java.time.Instant;

public class PieceJustificativeResponse {

    private Long id;
    private Long dossierId;
    private TypePieceJustificative type;
    private String nomOriginal;
    private String nomStocke;
    private String typeMime;
    private long tailleOctets;
    private Instant dateDepot;

    public PieceJustificativeResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDossierId() {
        return dossierId;
    }

    public void setDossierId(Long dossierId) {
        this.dossierId = dossierId;
    }

    public TypePieceJustificative getType() {
        return type;
    }

    public void setType(TypePieceJustificative type) {
        this.type = type;
    }

    public String getNomOriginal() {
        return nomOriginal;
    }

    public void setNomOriginal(String nomOriginal) {
        this.nomOriginal = nomOriginal;
    }

    public String getNomStocke() {
        return nomStocke;
    }

    public void setNomStocke(String nomStocke) {
        this.nomStocke = nomStocke;
    }

    public String getTypeMime() {
        return typeMime;
    }

    public void setTypeMime(String typeMime) {
        this.typeMime = typeMime;
    }

    public long getTailleOctets() {
        return tailleOctets;
    }

    public void setTailleOctets(long tailleOctets) {
        this.tailleOctets = tailleOctets;
    }

    public Instant getDateDepot() {
        return dateDepot;
    }

    public void setDateDepot(Instant dateDepot) {
        this.dateDepot = dateDepot;
    }
}
