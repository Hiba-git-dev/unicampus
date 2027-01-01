package ma.unicampus.internship.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignatureRequest(@NotBlank @Size(max = 150) String signataire) {
}
