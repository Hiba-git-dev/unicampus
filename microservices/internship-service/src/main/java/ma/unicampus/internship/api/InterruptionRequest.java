package ma.unicampus.internship.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InterruptionRequest(@NotBlank @Size(max = 500) String motif) {
}
