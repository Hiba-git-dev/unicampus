package ma.unicampus.core.api.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import ma.unicampus.core.domain.DecisionDeliberation;
import ma.unicampus.core.domain.SessionExamen;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

public final class ExamenDtos {

    private ExamenDtos() {
    }

    public record ExamenRequest(
            @NotNull Long moduleId,
            @NotNull SessionExamen session,
            @NotNull Long salleId,
            @NotNull Long surveillantId,
            @NotNull LocalDateTime dateDebut,
            @NotNull LocalDateTime dateFin
    ) {
    }

    public record ExamenResponse(
            Long id,
            Long moduleId,
            String moduleCode,
            SessionExamen session,
            Long salleId,
            String salleCode,
            Long surveillantId,
            LocalDateTime dateDebut,
            LocalDateTime dateFin
    ) {
    }

    public record NoteRequest(
            @NotNull Long etudiantId,
            @NotNull Long moduleId,
            @NotNull SessionExamen session,
            @DecimalMin("0.0") @DecimalMax("20.0") double valeur,
            Long enseignantId
    ) {
    }

    public record NoteResponse(
            Long id,
            Long etudiantId,
            Long moduleId,
            String moduleCode,
            SessionExamen session,
            double valeur,
            boolean validee,
            Instant dateSaisie
    ) {
    }

    public record DecisionModuleResponse(
            Long moduleId,
            String moduleCode,
            String intitule,
            double noteRetenue,
            double coefficient,
            int creditsEcts,
            DecisionDeliberation decision
    ) {
    }

    public record DeliberationResponse(
            Long id,
            Long etudiantId,
            Long semestreId,
            String semestreCode,
            double moyenneGenerale,
            DecisionDeliberation decision,
            List<DecisionModuleResponse> detailsModules,
            Instant dateDeliberation
    ) {
    }
}
