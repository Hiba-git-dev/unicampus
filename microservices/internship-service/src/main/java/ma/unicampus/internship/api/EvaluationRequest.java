package ma.unicampus.internship.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import ma.unicampus.internship.domain.SourceEvaluation;

import java.math.BigDecimal;

public record EvaluationRequest(
        @NotNull SourceEvaluation source,
        @NotNull @DecimalMin("0") @DecimalMax("20") @Digits(integer = 2, fraction = 2) BigDecimal note) {
}
