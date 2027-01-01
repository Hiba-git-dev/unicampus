package ma.unicampus.library.api.dto;

import ma.unicampus.library.domain.Ouvrage;

public record OuvrageResponse(Long id, String isbn, String titre, String auteur, String categorie,
                              Integer anneePublication) {

    public static OuvrageResponse de(Ouvrage o) {
        return new OuvrageResponse(o.getId(), o.getIsbn(), o.getTitre(), o.getAuteur(), o.getCategorie(),
                o.getAnneePublication());
    }
}
