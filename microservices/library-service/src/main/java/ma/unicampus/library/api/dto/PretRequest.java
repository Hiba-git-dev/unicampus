package ma.unicampus.library.api.dto;

import jakarta.validation.constraints.NotNull;

public record PretRequest(@NotNull Long exemplaireId, @NotNull Long etudiantId) {
}
