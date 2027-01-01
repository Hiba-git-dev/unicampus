package ma.unicampus.library.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LocalisationRequest(
        @NotBlank @Size(max = 50) String etablissementCode,
        @NotBlank @Size(max = 50) String rayon) {
}
