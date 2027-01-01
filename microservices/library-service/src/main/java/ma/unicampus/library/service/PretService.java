package ma.unicampus.library.service;

import ma.unicampus.commun.erreurs.ConflitException;
import ma.unicampus.commun.erreurs.IntrouvableException;
import ma.unicampus.commun.evenements.EvenementPublisher;
import ma.unicampus.library.api.dto.OuvrageEmprunte;
import ma.unicampus.library.api.dto.PretRequest;
import ma.unicampus.library.api.dto.PretResponse;
import ma.unicampus.library.domain.CompteLecteur;
import ma.unicampus.library.domain.Exemplaire;
import ma.unicampus.library.domain.Pret;
import ma.unicampus.library.domain.Reservation;
import ma.unicampus.library.domain.StatutExemplaire;
import ma.unicampus.library.domain.StatutReservation;
import ma.unicampus.library.repository.ExemplaireRepository;
import ma.unicampus.library.repository.OuvrageRepository;
import ma.unicampus.library.repository.PretRepository;
import ma.unicampus.library.repository.ReservationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Prêts, retours, retards et historique (F-16 à F-18, RM-04). */
@Service
@Transactional
public class PretService {

    private final OuvrageRepository ouvrages;
    private final ExemplaireRepository exemplaires;
    private final PretRepository prets;
    private final ReservationRepository reservations;
    private final ReservationService reservationService;
    private final EvenementPublisher evenements;
    private final Clock horloge;
    private final int dureePret;

    public PretService(OuvrageRepository ouvrages, ExemplaireRepository exemplaires, PretRepository prets,
                       ReservationRepository reservations, ReservationService reservationService,
                       EvenementPublisher evenements, Clock horloge,
                       @Value("${unicampus.bibliotheque.duree-pret:14}") int dureePret) {
        this.ouvrages = ouvrages;
        this.exemplaires = exemplaires;
        this.prets = prets;
        this.reservations = reservations;
        this.reservationService = reservationService;
        this.evenements = evenements;
        this.horloge = horloge;
        this.dureePret = dureePret;
    }

    public PretResponse emprunter(PretRequest r) {
        CompteLecteur compte = compte(r.etudiantId());
        if (!compte.peutEmprunter()) {
            throw new ConflitException(compte.bloque()
                    ? "Compte bibliothèque bloqué : plus de 3 retards dans l'année (RM-04)."
                    : "Droit d'emprunt suspendu : retard de plus de 7 jours (RM-04).");
        }
        Exemplaire exemplaire = verrouillerExemplaire(r.exemplaireId());
        switch (exemplaire.getStatut()) {
            case EMPRUNTE -> throw new ConflitException("Cet exemplaire est déjà emprunté.");
            case RESERVE -> honorerReservation(exemplaire, r.etudiantId());
            case DISPONIBLE -> { }
        }
        exemplaire.changerStatut(StatutExemplaire.EMPRUNTE);
        LocalDate aujourdhui = aujourdhui();
        Pret pret = prets.save(new Pret(exemplaire, r.etudiantId(), aujourdhui, aujourdhui.plusDays(dureePret)));
        return PretResponse.de(pret, aujourdhui);
    }

    public PretResponse retourner(Long pretId) {
        Pret pret = prets.findById(pretId)
                .orElseThrow(() -> new IntrouvableException("Le prêt demandé n'existe pas."));
        Exemplaire exemplaire = verrouillerExemplaire(pret.getExemplaire().getId());
        if (!pret.enCours()) {
            throw new ConflitException("Ce livre a déjà été rendu.");
        }
        pret.retourner(aujourdhui());
        reservationService.attribuer(exemplaire);
        return PretResponse.de(pret, aujourdhui());
    }

    @Transactional(readOnly = true)
    public CompteLecteur compte(Long etudiantId) {
        return CompteLecteur.calculer(prets.findByEtudiantIdAndRegulariseFalse(etudiantId), aujourdhui());
    }

    /** L'étudiant a payé ses pénalités : ses retards passés ne comptent plus. */
    public CompteLecteur regulariser(Long etudiantId) {
        List<Pret> retards = prets.findByEtudiantIdAndRegulariseFalse(etudiantId).stream()
                .filter(p -> p.joursRetard(aujourdhui()) > 0)
                .toList();
        if (retards.stream().anyMatch(Pret::enCours)) {
            throw new ConflitException("Les livres en retard doivent d'abord être rendus.");
        }
        retards.forEach(Pret::regulariser);
        return compte(etudiantId);
    }

    @Transactional(readOnly = true)
    public List<PretResponse> historiqueEtudiant(Long etudiantId) {
        return versReponses(prets.findByEtudiantIdOrderByDateEmpruntDescIdDesc(etudiantId));
    }

    @Transactional(readOnly = true)
    public List<PretResponse> historiqueOuvrage(Long ouvrageId) {
        return versReponses(prets.findByExemplaireOuvrageIdOrderByDateEmpruntDescIdDesc(ouvrageId));
    }

    @Transactional(readOnly = true)
    public List<OuvrageEmprunte> plusEmpruntes(LocalDate debut, LocalDate fin, String etablissement, int limite) {
        return prets.plusEmpruntes(
                debut == null ? LocalDate.of(1970, 1, 1) : debut,
                fin == null ? aujourdhui() : fin,
                etablissement.trim(), PageRequest.of(0, limite));
    }

    /** F-17 : une alerte au premier jour de retard, une autre à la suspension. */
    public int alerterRetards() {
        LocalDate aujourdhui = aujourdhui();
        int alertes = 0;
        for (Pret p : prets.findByDateRetourIsNullAndNiveauAlerteLessThanAndDateEcheanceBefore(2, aujourdhui)) {
            long jours = p.joursRetard(aujourdhui);
            int niveau = jours > CompteLecteur.JOURS_TOLERES ? 2 : 1;
            if (niveau > p.getNiveauAlerte()) {
                p.alerter(niveau);
                alertes++;
                evenements.publier("RETARD_PRET", Map.of(
                        "pretId", p.getId(), "etudiantId", p.getEtudiantId(),
                        "titre", p.getExemplaire().getOuvrage().getTitre(),
                        "joursRetard", jours, "suspendu", niveau == 2,
                        "penalite", CompteLecteur.penalite(jours)));
            }
        }
        return alertes;
    }

    /** RM-04 : un exemplaire réservé ne part qu'avec l'étudiant qui l'a réservé. */
    private void honorerReservation(Exemplaire exemplaire, Long etudiantId) {
        Reservation reservation = reservations
                .findByExemplaireIdAndStatut(exemplaire.getId(), StatutReservation.PRETE)
                .filter(res -> res.getEtudiantId().equals(etudiantId))
                .orElseThrow(() -> new ConflitException("Cet exemplaire est réservé à un autre étudiant (RM-04)."));
        reservation.terminer(StatutReservation.HONOREE);
    }

    /** Verrouille l'ouvrage avant de lire le statut de l'exemplaire. */
    private Exemplaire verrouillerExemplaire(Long exemplaireId) {
        Long ouvrageId = exemplaires.trouverOuvrageId(exemplaireId)
                .orElseThrow(() -> new IntrouvableException("L'exemplaire demandé n'existe pas."));
        ouvrages.verrouiller(ouvrageId);
        return exemplaires.findById(exemplaireId).orElseThrow();
    }

    private List<PretResponse> versReponses(List<Pret> liste) {
        return liste.stream().map(p -> PretResponse.de(p, aujourdhui())).toList();
    }

    private LocalDate aujourdhui() {
        return LocalDate.now(horloge);
    }
}
