package ma.unicampus.core.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.unicampus.core.domain.TypeSanction;

import java.time.LocalDate;

public class SanctionRequest {

    @NotNull
    private TypeSanction type;

    @NotBlank
    @Size(max = 500)
    private String motif;

    @NotNull
    private LocalDate dateSanction;

    private LocalDate dateFin;

    public SanctionRequest() {
    }

    public TypeSanction getType() {
        return type;
    }

    public void setType(TypeSanction type) {
        this.type = type;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public LocalDate getDateSanction() {
        return dateSanction;
    }

    public void setDateSanction(LocalDate dateSanction) {
        this.dateSanction = dateSanction;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }
}
