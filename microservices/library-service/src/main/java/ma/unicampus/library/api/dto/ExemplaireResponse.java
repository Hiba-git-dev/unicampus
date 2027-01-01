package ma.unicampus.library.api.dto;

import ma.unicampus.library.domain.Exemplaire;
import ma.unicampus.library.domain.StatutExemplaire;

public record ExemplaireResponse(Long id, Long ouvrageId, String codeBarres, String etablissementCode,
                                 String rayon, StatutExemplaire statut) {

    public static ExemplaireResponse de(Exemplaire e) {
        return new ExemplaireResponse(e.getId(), e.getOuvrage().getId(), e.getCodeBarres(),
                e.getEtablissementCode(), e.getRayon(), e.getStatut());
    }
}
