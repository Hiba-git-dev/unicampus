package ma.unicampus.library.api.dto;

import ma.unicampus.library.domain.Reservation;
import ma.unicampus.library.domain.StatutReservation;

import java.time.LocalDate;

public record ReservationResponse(Long id, Long ouvrageId, String titre, Long etudiantId, StatutReservation statut,
                                  Long exemplaireId, LocalDate expireLe) {

    public static ReservationResponse de(Reservation r) {
        return new ReservationResponse(r.getId(), r.getOuvrage().getId(), r.getOuvrage().getTitre(),
                r.getEtudiantId(), r.getStatut(),
                r.getExemplaire() == null ? null : r.getExemplaire().getId(), r.getExpireLe());
    }
}
