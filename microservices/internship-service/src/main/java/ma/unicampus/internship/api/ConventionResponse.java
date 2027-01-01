package ma.unicampus.internship.api;

import ma.unicampus.internship.domain.Convention;
import ma.unicampus.internship.domain.StatutConvention;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ConventionResponse(Long id, String reference, Long etudiantId, String filiereCode, String entreprise,
                                 String sujet, String encadrantEmail, LocalDate dateDebut, LocalDate dateFin,
                                 StatutConvention statut, String signataireEntreprise, BigDecimal noteEntreprise,
                                 BigDecimal noteEncadrant, String motifInterruption) {

    public static ConventionResponse de(Convention c) {
        return new ConventionResponse(c.getId(), c.getReference(), c.getEtudiantId(), c.getFiliereCode(),
                c.getEntreprise(), c.getSujet(), c.getEncadrantEmail(), c.getDateDebut(), c.getDateFin(),
                c.getStatut(), c.getSignataireEntreprise(), c.getNoteEntreprise(), c.getNoteEncadrant(),
                c.getMotifInterruption());
    }
}
