package ma.unicampus.library.api.dto;

/** Ligne du classement "ouvrages les plus empruntés" pour le tableau de bord (F-30). */
public record OuvrageEmprunte(Long ouvrageId, String titre, String auteur, long nombrePrets) {
}
