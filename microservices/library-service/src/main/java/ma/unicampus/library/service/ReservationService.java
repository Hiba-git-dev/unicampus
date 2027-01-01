package ma.unicampus.library.service;

import ma.unicampus.commun.erreurs.ConflitException;
import ma.unicampus.commun.erreurs.IntrouvableException;
import ma.unicampus.commun.evenements.EvenementPublisher;
import ma.unicampus.library.api.dto.ReservationRequest;
import ma.unicampus.library.api.dto.ReservationResponse;
import ma.unicampus.library.domain.Exemplaire;
import ma.unicampus.library.domain.Ouvrage;
import ma.unicampus.library.domain.Reservation;
import ma.unicampus.library.domain.StatutExemplaire;
import ma.unicampus.library.domain.StatutReservation;
import ma.unicampus.library.repository.ExemplaireRepository;
import ma.unicampus.library.repository.OuvrageRepository;
import ma.unicampus.library.repository.ReservationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static ma.unicampus.library.domain.StatutReservation.ANNULEE;
import static ma.unicampus.library.domain.StatutReservation.EN_ATTENTE;
import static ma.unicampus.library.domain.StatutReservation.EXPIREE;
import static ma.unicampus.library.domain.StatutReservation.PRETE;

/** File d'attente des ouvrages indisponibles (F-16). */
@Service
@Transactional
public class ReservationService {

    private final OuvrageRepository ouvrages;
    private final ExemplaireRepository exemplaires;
    private final ReservationRepository reservations;
    private final EvenementPublisher evenements;
    private final Clock horloge;
    private final int joursRetrait;

    public ReservationService(OuvrageRepository ouvrages, ExemplaireRepository exemplaires,
                              ReservationRepository reservations, EvenementPublisher evenements, Clock horloge,
                              @Value("${unicampus.bibliotheque.jours-retrait:3}") int joursRetrait) {
        this.ouvrages = ouvrages;
        this.exemplaires = exemplaires;
        this.reservations = reservations;
        this.evenements = evenements;
        this.horloge = horloge;
        this.joursRetrait = joursRetrait;
    }

    public ReservationResponse reserver(ReservationRequest r) {
        Ouvrage ouvrage = verrouiller(r.ouvrageId());
        if (exemplaires.existsByOuvrageIdAndStatut(ouvrage.getId(), StatutExemplaire.DISPONIBLE)) {
            throw new ConflitException("Un exemplaire est disponible : il peut être emprunté directement.");
        }
        if (reservations.existsByOuvrageIdAndEtudiantIdAndStatutIn(ouvrage.getId(), r.etudiantId(),
                List.of(EN_ATTENTE, PRETE))) {
            throw new ConflitException("Cet étudiant a déjà réservé cet ouvrage.");
        }
        return ReservationResponse.de(reservations.save(
                new Reservation(ouvrage, r.etudiantId(), horloge.instant())));
    }

    @Transactional(readOnly = true)
    public Long etudiantDe(Long reservationId) {
        return trouver(reservationId).getEtudiantId();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> listerParEtudiant(Long etudiantId) {
        return reservations.findByEtudiantIdOrderByCreeLeDesc(etudiantId).stream()
                .map(ReservationResponse::de).toList();
    }

    public void annuler(Long reservationId) {
        terminer(trouver(reservationId), ANNULEE);
    }

    /** Un exemplaire non retiré à temps passe à l'étudiant suivant. */
    public int expirer() {
        List<Reservation> expirees = reservations.findByStatutAndExpireLeBefore(PRETE, LocalDate.now(horloge));
        expirees.forEach(r -> terminer(r, EXPIREE));
        return expirees.size();
    }

    /** Met l'exemplaire de côté pour le premier de la file, sinon le rend disponible. */
    void attribuer(Exemplaire exemplaire) {
        Ouvrage ouvrage = exemplaire.getOuvrage();
        reservations.findFirstByOuvrageIdAndStatutOrderByCreeLeAscIdAsc(ouvrage.getId(), EN_ATTENTE)
                .ifPresentOrElse(r -> {
                    LocalDate limite = LocalDate.now(horloge).plusDays(joursRetrait);
                    r.attribuer(exemplaire, limite);
                    exemplaire.changerStatut(StatutExemplaire.RESERVE);
                    evenements.publier("RESERVATION_PRETE", Map.of(
                            "reservationId", r.getId(), "etudiantId", r.getEtudiantId(),
                            "titre", ouvrage.getTitre(), "expireLe", limite.toString()));
                }, () -> exemplaire.changerStatut(StatutExemplaire.DISPONIBLE));
    }

    private void terminer(Reservation r, StatutReservation fin) {
        verrouiller(r.getOuvrage().getId());
        if (r.getStatut() != EN_ATTENTE && r.getStatut() != PRETE) {
            throw new ConflitException("Cette réservation est déjà terminée.");
        }
        boolean prete = r.getStatut() == PRETE;
        r.terminer(fin);
        if (prete) {
            attribuer(r.getExemplaire());
        }
    }

    private Reservation trouver(Long id) {
        return reservations.findById(id)
                .orElseThrow(() -> new IntrouvableException("La réservation demandée n'existe pas."));
    }

    private Ouvrage verrouiller(Long ouvrageId) {
        return ouvrages.verrouiller(ouvrageId)
                .orElseThrow(() -> new IntrouvableException("L'ouvrage demandé n'existe pas."));
    }
}
