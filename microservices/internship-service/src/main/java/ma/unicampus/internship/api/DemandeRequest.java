package ma.unicampus.internship.api;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DemandeRequest(
        @NotNull Long etudiantId,
        @NotBlank @Size(max = 50) String filiereCode,
        @NotBlank @Size(max = 150) String entreprise,
        @NotBlank @Size(max = 500) String sujet,
        @NotBlank @Email @Size(max = 150) String encadrantEmail,
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFin) {

    @JsonIgnore
    @AssertTrue(message = "La date de fin doit suivre la date de début")
    public boolean isPeriodeValide() {
        return dateDebut == null || dateFin == null || dateFin.isAfter(dateDebut);
    }
}
