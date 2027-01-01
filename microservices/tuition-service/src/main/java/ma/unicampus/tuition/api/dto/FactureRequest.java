package ma.unicampus.tuition.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Aussi le contenu de l'événement JMS ETUDIANT_INSCRIT. */
public record FactureRequest(
        @NotNull Long etudiantId,
        @NotBlank @Size(max = 50) String cne,
        @NotBlank @Size(max = 50) String filiereCode,
        @NotBlank @Size(max = 50) String etablissementCode,
        @NotNull Boolean boursier,
        @NotNull @Min(2000) @Max(2100) Integer annee) {
}
