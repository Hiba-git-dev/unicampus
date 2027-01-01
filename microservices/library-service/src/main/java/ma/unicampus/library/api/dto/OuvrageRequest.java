package ma.unicampus.library.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OuvrageRequest(
        @NotBlank @Pattern(regexp = "\\d{9}[\\dX]|\\d{13}", message = "ISBN de 10 ou 13 caractères, sans tiret")
        String isbn,
        @NotBlank @Size(max = 255) String titre,
        @NotBlank @Size(max = 255) String auteur,
        @Size(max = 100) String categorie,
        @Min(1400) @Max(2100) Integer anneePublication) {
}
