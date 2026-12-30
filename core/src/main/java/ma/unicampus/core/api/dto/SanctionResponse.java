package ma.unicampus.core.api.dto;

import ma.unicampus.core.domain.TypeSanction;

import java.time.LocalDate;

public class SanctionResponse {

    private Long id;
    private TypeSanction type;
    private String motif;
    private LocalDate dateSanction;
    private LocalDate dateFin;
    private boolean active;

    public SanctionResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
