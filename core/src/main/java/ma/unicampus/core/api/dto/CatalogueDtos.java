package ma.unicampus.core.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ma.unicampus.core.domain.TypeSalle;
import ma.unicampus.core.domain.TypeSeance;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public final class CatalogueDtos {

    private CatalogueDtos() {
    }

    public record EtablissementRequest(
            @NotBlank String code,
            @NotBlank String nom,
            String rue,
            String ville,
            String codePostal,
            String pays
    ) {
    }

    public record EtablissementResponse(
            Long id,
            String code,
            String nom,
            String rue,
            String ville,
            String codePostal,
            String pays
    ) {
    }

    public record SemestreRequest(
            @NotBlank String code,
            @Min(1) int numero,
            @NotBlank String anneeUniversitaire,
            @NotNull LocalDate dateDebut,
            @NotNull LocalDate dateFin,
            LocalDate dateEcheanceInscription,
            @NotNull Long filiereId
    ) {
    }

    public record SemestreResponse(
            Long id,
            String code,
            int numero,
            String anneeUniversitaire,
            LocalDate dateDebut,
            LocalDate dateFin,
            LocalDate dateEcheanceInscription,
            Long filiereId
    ) {
    }

    public record ModuleRequest(
            @NotBlank String code,
            @NotBlank String intitule,
            @Min(1) int creditsEcts,
            double coefficient,
            boolean optionnel,
            @Min(1) int capaciteMax,
            @NotNull Long semestreId,
            Long responsableId,
            Set<Long> prerequisIds
    ) {
    }

    public record ModuleResponse(
            Long id,
            String code,
            String intitule,
            int creditsEcts,
            double coefficient,
            boolean optionnel,
            int capaciteMax,
            int placesOccupees,
            Long semestreId,
            Long responsableId,
            Set<Long> prerequisIds,
            Long version
    ) {
    }

    public record GroupeRequest(
            @NotBlank String code,
            @NotBlank String libelle,
            @Min(1) int capacite,
            @NotNull Long semestreId
    ) {
    }

    public record GroupeResponse(
            Long id,
            String code,
            String libelle,
            int capacite,
            Long semestreId
    ) {
    }

    public record SalleRequest(
            @NotBlank String code,
            @NotBlank String nom,
            @Min(1) int capacite,
            @NotNull TypeSalle type,
            @NotNull Long etablissementId
    ) {
    }

    public record SalleResponse(
            Long id,
            String code,
            String nom,
            int capacite,
            TypeSalle type,
            Long etablissementId
    ) {
    }

    public record SeanceRequest(
            @NotNull Long moduleId,
            @NotNull Long enseignantId,
            @NotNull Long groupeId,
            @NotNull Long salleId,
            @NotNull TypeSeance type,
            @NotNull LocalDateTime dateDebut,
            @NotNull LocalDateTime dateFin
    ) {
    }

    public record SeanceResponse(
            Long id,
            Long moduleId,
            String moduleCode,
            Long enseignantId,
            Long groupeId,
            String groupeCode,
            Long salleId,
            String salleCode,
            TypeSeance type,
            LocalDateTime dateDebut,
            LocalDateTime dateFin
    ) {
    }
}
