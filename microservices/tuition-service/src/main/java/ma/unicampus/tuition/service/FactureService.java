package ma.unicampus.tuition.service;

import ma.unicampus.commun.PageResponse;
import ma.unicampus.commun.erreurs.ConflitException;
import ma.unicampus.commun.erreurs.IntrouvableException;
import ma.unicampus.commun.evenements.EvenementPublisher;
import ma.unicampus.tuition.api.dto.FactureRequest;
import ma.unicampus.tuition.api.dto.FactureResponse;
import ma.unicampus.tuition.api.dto.ImpayeResponse;
import ma.unicampus.tuition.api.dto.PaiementRequest;
import ma.unicampus.tuition.api.dto.RecouvrementResponse;
import ma.unicampus.tuition.domain.Bareme;
import ma.unicampus.tuition.domain.Echeance;
import ma.unicampus.tuition.domain.Facture;
import ma.unicampus.tuition.domain.ModePaiement;
import ma.unicampus.tuition.domain.StatutFacture;
import ma.unicampus.tuition.ministere.StatutBourse;
import ma.unicampus.tuition.repository.FactureRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Opérations en base sur les factures et paiements. L'appel SOAP est dans {@link FacturationService}. */
@Service
@Transactional
public class FactureService {

    /** Jeton fictif qui simule une carte refusée en démonstration. */
    public static final String CARTE_REFUSEE = "carte-refusee";

    private final FactureRepository factures;
    private final Bareme bareme;
    private final EvenementPublisher evenements;
    private final Clock horloge;

    public FactureService(FactureRepository factures, Bareme bareme, EvenementPublisher evenements, Clock horloge) {
        this.factures = factures;
        this.bareme = bareme;
        this.evenements = evenements;
        this.horloge = horloge;
    }

    /** Un non-boursier est facturé tout de suite ; un boursier attend la réponse du Ministère. */
    public FactureResponse creer(FactureRequest r) {
        if (factures.existsByEtudiantIdAndAnnee(r.etudiantId(), r.annee())) {
            throw new ConflitException("Cet étudiant a déjà une facture pour cette année.");
        }
        Facture facture = factures.save(new Facture(r.etudiantId(), r.cne(), r.filiereCode(), r.etablissementCode(),
                r.annee(), bareme.tarif(r.filiereCode()), aujourdhui()));
        if (!r.boursier()) {
            emettre(facture, StatutBourse.AUCUNE);
        }
        return FactureResponse.de(facture);
    }

    public FactureResponse appliquerBourse(Long id, StatutBourse statut) {
        Facture facture = verrouiller(id);
        if (facture.getStatut() == StatutFacture.EN_ATTENTE_MINISTERE) {
            emettre(facture, statut);
        }
        return FactureResponse.de(facture);
    }

    public FactureResponse payer(Long id, PaiementRequest r) {
        Facture facture = verrouiller(id);
        if (facture.getStatut() == StatutFacture.EN_ATTENTE_MINISTERE) {
            throw new ConflitException("Le montant définitif attend la réponse du Ministère.");
        }
        if (r.montant().compareTo(facture.getReste()) > 0) {
            throw new ConflitException("Le montant dépasse le reste à payer : " + facture.getReste() + " MAD.");
        }
        if (r.mode() == ModePaiement.CARTE && CARTE_REFUSEE.equals(r.jetonCarte())) {
            throw new PaiementRefuseException();
        }
        facture.payer(r.montant(), r.mode(), UUID.randomUUID().toString(), horloge.instant());
        evenements.publier("PAIEMENT_RECU", Map.of("factureId", facture.getId(),
                "etudiantId", facture.getEtudiantId(), "montant", r.montant(), "reste", facture.getReste()));
        return FactureResponse.de(facture);
    }

    @Transactional(readOnly = true)
    public FactureResponse trouver(Long id) {
        return FactureResponse.de(facture(id));
    }

    @Transactional(readOnly = true)
    public String cne(Long id) {
        return facture(id).getCne();
    }

    @Transactional(readOnly = true)
    public byte[] pdf(Long id) {
        return FacturePdf.generer(facture(id));
    }

    @Transactional(readOnly = true)
    public List<FactureResponse> listerParEtudiant(Long etudiantId) {
        return factures.findByEtudiantIdOrderByAnneeDesc(etudiantId).stream().map(FactureResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<FactureResponse> lister(StatutFacture statut, int page, int size) {
        PageRequest pagination = PageRequest.of(page, size, Sort.by("id").descending());
        return PageResponse.de((statut == null ? factures.findAll(pagination)
                : factures.findByStatut(statut, pagination)).map(FactureResponse::de));
    }

    @Transactional(readOnly = true)
    public List<Long> enAttenteMinistere() {
        return factures.trouverIds(StatutFacture.EN_ATTENTE_MINISTERE);
    }

    @Transactional(readOnly = true)
    public List<ImpayeResponse> impayes() {
        return factures.avecEcheanceDepassee(aujourdhui()).stream()
                .flatMap(f -> f.impayees(aujourdhui()).stream().map(e -> new ImpayeResponse(f.getId(), f.getNumero(),
                        f.getEtudiantId(), e.getRang(), e.getDate(), f.resteSur(e))))
                .toList();
    }

    /** Prévient l'étudiant une seule fois par échéance impayée. */
    public int signalerImpayes() {
        int signales = 0;
        for (Facture f : factures.avecEcheanceDepassee(aujourdhui())) {
            for (Echeance e : f.impayees(aujourdhui())) {
                if (!e.isSignalee()) {
                    e.signaler();
                    signales++;
                    evenements.publier("ECHEANCE_IMPAYEE", Map.of("factureId", f.getId(),
                            "etudiantId", f.getEtudiantId(), "montant", f.resteSur(e),
                            "dateEcheance", e.getDate().toString()));
                }
            }
        }
        return signales;
    }

    @Transactional(readOnly = true)
    public RecouvrementResponse recouvrement(Integer annee, String filiere, String etablissement,
                                             LocalDate debut, LocalDate fin) {
        int a = annee == null ? 0 : annee;
        LocalDate du = debut == null ? LocalDate.of(1970, 1, 1) : debut;
        LocalDate au = fin == null ? aujourdhui() : fin;
        BigDecimal facture = factures.totalFacture(a, filiere.trim(), etablissement.trim(), du, au);
        BigDecimal encaisse = factures.totalEncaisse(a, filiere.trim(), etablissement.trim(), du, au);
        BigDecimal taux = facture.signum() == 0 ? BigDecimal.ZERO
                : encaisse.multiply(BigDecimal.valueOf(100)).divide(facture, 1, RoundingMode.HALF_UP);
        return new RecouvrementResponse(facture, encaisse, facture.subtract(encaisse), taux);
    }

    private void emettre(Facture facture, StatutBourse statut) {
        facture.emettre(bareme.reduction(facture.getMontantBrut(), statut),
                aujourdhui().plusMonths(1), bareme.nombreEcheances(), bareme.moisEntreEcheances());
        evenements.publier("FACTURE_EMISE", Map.of("factureId", facture.getId(),
                "etudiantId", facture.getEtudiantId(), "numero", facture.getNumero(),
                "montant", facture.getMontantNet()));
    }

    private Facture facture(Long id) {
        return factures.findById(id).orElseThrow(FactureService::inconnue);
    }

    private Facture verrouiller(Long id) {
        return factures.verrouiller(id).orElseThrow(FactureService::inconnue);
    }

    private static IntrouvableException inconnue() {
        return new IntrouvableException("La facture demandée n'existe pas.");
    }

    private LocalDate aujourdhui() {
        return LocalDate.now(horloge);
    }
}
