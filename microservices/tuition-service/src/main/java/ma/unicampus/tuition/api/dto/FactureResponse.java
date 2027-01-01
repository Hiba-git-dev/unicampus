package ma.unicampus.tuition.api.dto;

import ma.unicampus.tuition.domain.Facture;
import ma.unicampus.tuition.domain.ModePaiement;
import ma.unicampus.tuition.domain.StatutFacture;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record FactureResponse(Long id, String numero, Long etudiantId, String filiereCode, String etablissementCode,
                              int annee, StatutFacture statut, BigDecimal montantBrut, BigDecimal reduction,
                              BigDecimal montantNet, BigDecimal paye, BigDecimal reste,
                              List<LigneEcheance> echeances, List<LignePaiement> paiements) {

    public record LigneEcheance(int rang, LocalDate date, BigDecimal montant, BigDecimal reste) {
    }

    public record LignePaiement(Instant date, BigDecimal montant, ModePaiement mode, String reference) {
    }

    public static FactureResponse de(Facture f) {
        return new FactureResponse(f.getId(), f.getNumero(), f.getEtudiantId(), f.getFiliereCode(),
                f.getEtablissementCode(), f.getAnnee(), f.getStatut(), f.getMontantBrut(), f.getReduction(),
                f.getMontantNet(), f.getPaye(), f.getReste(),
                f.getEcheances().stream()
                        .map(e -> new LigneEcheance(e.getRang(), e.getDate(), e.getMontant(), f.resteSur(e))).toList(),
                f.getPaiements().stream()
                        .map(p -> new LignePaiement(p.getPayeLe(), p.getMontant(), p.getMode(), p.getReference()))
                        .toList());
    }
}
