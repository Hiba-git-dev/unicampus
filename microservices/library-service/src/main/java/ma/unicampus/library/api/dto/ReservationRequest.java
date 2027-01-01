package ma.unicampus.library.api.dto;

import jakarta.validation.constraints.NotNull;

public record ReservationRequest(@NotNull Long ouvrageId, @NotNull Long etudiantId) {
}
