package ma.unicampus.core.api.dto;

import jakarta.validation.constraints.NotNull;
import ma.unicampus.core.domain.StatutInscription;
import ma.unicampus.core.domain.StatutListeAttente;
import ma.unicampus.core.validation.ForcageValide;

import java.time.Instant;
import java.util.List;

public final class InscriptionDtos {

    private InscriptionDtos() {
    }

    @ForcageValide
    public record InscriptionRequest(
            @NotNull Long etudiantId,
            @NotNull Long moduleId,
            boolean forceeParResponsable,
            String justificationForcage
    ) {
    }

    public record InscriptionResponse(
            Long id,
            Long etudiantId,
            Long moduleId,
            String moduleCode,
            StatutInscription statut,
            Instant dateReservation,
            Instant dateValidation,
            boolean forceeParResponsable,
            String justificationForcage,
            Long version
    ) {
    }

    public record ListeAttenteResponse(
            Long id,
            Long etudiantId,
            Long moduleId,
            StatutListeAttente statut,
            Instant dateInscription,
            Instant dateProposition,
            Instant dateExpiration
    ) {
    }

    public record WizardEtapeResponse(
            Long etudiantId,
            Long filiereId,
            Long semestreId,
            List<Long> modulesSelectionnes,
            String etape
    ) {
    }
}
