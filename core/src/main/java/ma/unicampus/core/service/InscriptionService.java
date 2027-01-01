package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.interceptor.Interceptors;
import ma.unicampus.core.security.Audit;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionRequest;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionResponse;
import ma.unicampus.core.api.dto.InscriptionDtos.ListeAttenteResponse;
import ma.unicampus.core.domain.EntreeListeAttente;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.InscriptionPedagogique;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.StatutInscription;
import ma.unicampus.core.domain.StatutListeAttente;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Stateless
@TransactionAttribute(TransactionAttributeType.REQUIRED)
@RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
@Interceptors(Audit.class)
public class InscriptionService {

    public static final int MAX_CREDITS_SEMESTRE = 36;
    public static final Duration DELAI_RESERVATION = Duration.ofHours(48);
    public static final Duration DELAI_ACCEPTATION_ATTENTE = Duration.ofHours(24);

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    @EJB
    private EvenementMetierPublisher eventPublisher;

    public InscriptionResponse inscrire(InscriptionRequest request) {
        return inscrire(request, Instant.now());
    }

    public InscriptionResponse inscrire(InscriptionRequest request, Instant maintenant) {
        Etudiant etudiant = entityManager.find(Etudiant.class, request.etudiantId());
        if (etudiant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }
        if (etudiant.isArchive()) {
            throw new MetierException(MetierException.ErrorCode.CONFLICT, "Un étudiant archivé ne peut pas s’inscrire.");
        }
        Module module = entityManager.find(Module.class, request.moduleId());
        if (module == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le module demandé n’existe pas.");
        }

        verifierPrerequis(etudiant, module, request);
        verifierPlafondCredits(etudiant, module);

        if (!module.aDesPlacesDisponibles()) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Le module est complet. Vous pouvez rejoindre la liste d’attente."
            );
        }

        module.setPlacesOccupees(module.getPlacesOccupees() + 1);
        InscriptionPedagogique inscription = new InscriptionPedagogique(etudiant, module, maintenant);
        if (request.forceeParResponsable()) {
            inscription.setForceeParResponsable(true);
            inscription.setJustificationForcage(request.justificationForcage().trim());
        }

        try {
            entityManager.persist(inscription);
            entityManager.flush();
        } catch (OptimisticLockException e) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "La dernière place de ce module vient d’être attribuée à un autre étudiant (RM-07)."
            );
        }

        if (request.forceeParResponsable() && eventPublisher != null) {
            Long responsableId = module.getResponsable() != null ? module.getResponsable().getId() : null;
            eventPublisher.publier(
                    "PREREQUIS_FORCE",
                    "{\"etudiantId\":" + etudiant.getId()
                            + ",\"moduleId\":" + module.getId()
                            + ",\"enseignantId\":" + responsableId
                            + ",\"justification\":\"" + echapperJson(request.justificationForcage().trim()) + "\"}"
            );
        }

        return versResponse(inscription);
    }

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
    public InscriptionResponse validerInscription(Long inscriptionId, Instant maintenant) {
        InscriptionPedagogique inscription = entityManager.find(InscriptionPedagogique.class, inscriptionId);
        if (inscription == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’inscription demandée n’existe pas.");
        }
        if (inscription.getStatut() != StatutInscription.RESERVEE) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Seule une inscription réservée peut être validée."
            );
        }
        inscription.setStatut(StatutInscription.VALIDEE);
        inscription.setDateValidation(maintenant);
        entityManager.flush();

        if (eventPublisher != null) {
            eventPublisher.publier(
                    "INSCRIPTION_VALIDEE",
                    "{\"inscriptionId\":" + inscription.getId()
                            + ",\"etudiantId\":" + inscription.getEtudiant().getId()
                            + ",\"moduleId\":" + inscription.getModule().getId() + "}"
            );
        }
        return versResponse(inscription);
    }

    public ListeAttenteResponse ajouterListeAttente(Long etudiantId, Long moduleId, Instant maintenant) {
        Etudiant etudiant = entityManager.find(Etudiant.class, etudiantId);
        if (etudiant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }
        Module module = entityManager.find(Module.class, moduleId);
        if (module == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le module demandé n’existe pas.");
        }
        EntreeListeAttente entree = new EntreeListeAttente(etudiant, module, maintenant);
        entityManager.persist(entree);
        entityManager.flush();
        return versListeAttenteResponse(entree);
    }

    public InscriptionResponse accepterProposition(Long entreeId, Instant maintenant) {
        EntreeListeAttente entree = entityManager.find(EntreeListeAttente.class, entreeId);
        if (entree == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’entrée de liste d’attente n’existe pas.");
        }
        if (entree.getStatut() != StatutListeAttente.PROPOSEE) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Aucune place n’est actuellement proposée à cet étudiant."
            );
        }
        if (entree.getDateExpiration() != null && maintenant.isAfter(entree.getDateExpiration())) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Le délai de 24 h pour accepter la place est expiré (RM-01)."
            );
        }

        Module module = entree.getModule();
        module.setPlacesOccupees(module.getPlacesOccupees() + 1);
        entree.setStatut(StatutListeAttente.ACCEPTEE);

        InscriptionPedagogique inscription = new InscriptionPedagogique(entree.getEtudiant(), module, maintenant);
        inscription.setStatut(StatutInscription.VALIDEE);
        inscription.setDateValidation(maintenant);
        entityManager.persist(inscription);
        entityManager.flush();
        return versResponse(inscription);
    }

    @jakarta.annotation.security.PermitAll
    @jakarta.interceptor.ExcludeClassInterceptors
    public ResultatExpirations traiterExpirations(Instant maintenant) {
        int liberees = 0;
        int expirees = 0;
        int propositions = 0;

        Instant limiteReservation = maintenant.minus(DELAI_RESERVATION);
        List<InscriptionPedagogique> reservationsExpirees = entityManager
                .createNamedQuery(InscriptionPedagogique.FIND_RESERVATIONS_EXPIREES, InscriptionPedagogique.class)
                .setParameter("limite", limiteReservation)
                .getResultList();

        for (InscriptionPedagogique inscription : reservationsExpirees) {
            inscription.setStatut(StatutInscription.LIBEREE);
            Module module = inscription.getModule();
            if (module.getPlacesOccupees() > 0) {
                module.setPlacesOccupees(module.getPlacesOccupees() - 1);
            }
            liberees++;
            if (proposerAuSuivant(module, maintenant)) {
                propositions++;
            }
        }

        List<EntreeListeAttente> propositionsExpirees = entityManager
                .createNamedQuery(EntreeListeAttente.FIND_PROPOSITIONS_EXPIREES, EntreeListeAttente.class)
                .setParameter("maintenant", maintenant)
                .getResultList();

        for (EntreeListeAttente entree : propositionsExpirees) {
            entree.setStatut(StatutListeAttente.EXPIREE);
            expirees++;
            if (proposerAuSuivant(entree.getModule(), maintenant)) {
                propositions++;
            }
        }

        entityManager.flush();
        return new ResultatExpirations(liberees, expirees, propositions);
    }

    @jakarta.inject.Inject private ma.unicampus.core.security.Identite identite;
    @jakarta.inject.Inject private ma.unicampus.core.security.Acces acces;

    @RolesAllowed({"ENSEIGNANT", "RESPONSABLE_FILIERE", "ETUDIANT", "SCOLARITE"})
    public List<InscriptionResponse> listerParEtudiant(Long etudiantId) {
        return entityManager.createNamedQuery(InscriptionPedagogique.FIND_BY_ETUDIANT, InscriptionPedagogique.class)
                .setParameter("etudiantId", etudiantId)
                .getResultList()
                .stream()
                .filter(i -> !identite.est("ENSEIGNANT") || (i.getStatut() == StatutInscription.VALIDEE
                        && acces.module(i.getModule().getId())))
                .map(this::versResponse)
                .toList();
    }

    private boolean proposerAuSuivant(Module module, Instant maintenant) {
        List<EntreeListeAttente> candidats = entityManager
                .createNamedQuery(EntreeListeAttente.FIND_PREMIER_EN_ATTENTE, EntreeListeAttente.class)
                .setParameter("moduleId", module.getId())
                .setMaxResults(1)
                .getResultList();

        if (candidats.isEmpty()) {
            return false;
        }
        EntreeListeAttente suivant = candidats.get(0);
        suivant.setStatut(StatutListeAttente.PROPOSEE);
        suivant.setDateProposition(maintenant);
        suivant.setDateExpiration(maintenant.plus(DELAI_ACCEPTATION_ATTENTE));

        if (eventPublisher != null) {
            eventPublisher.publier(
                    "PLACE_PROPOSEE",
                    "{\"entreeId\":" + suivant.getId()
                            + ",\"etudiantId\":" + suivant.getEtudiant().getId()
                            + ",\"moduleId\":" + module.getId()
                            + ",\"expiration\":\"" + suivant.getDateExpiration() + "\"}"
            );
        }
        return true;
    }

    private void verifierPrerequis(Etudiant etudiant, Module module, InscriptionRequest request) {
        Set<Module> prerequis = module.getPrerequis();
        if (prerequis == null || prerequis.isEmpty()) {
            return;
        }
        Set<Long> valides = new HashSet<>(entityManager
                .createNamedQuery(InscriptionPedagogique.FIND_VALIDES_MODULE_IDS, Long.class)
                .setParameter("etudiantId", etudiant.getId())
                .getResultList());

        List<String> manquants = prerequis.stream()
                .filter(p -> !valides.contains(p.getId()))
                .map(Module::getCode)
                .sorted()
                .collect(Collectors.toList());

        if (manquants.isEmpty()) {
            return;
        }
        if (!request.forceeParResponsable()) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Prérequis non validés (RM-02) : " + String.join(", ", manquants)
            );
        }
        String justification = request.justificationForcage();
        if (justification == null || justification.trim().length() < 10) {
            throw new MetierException(
                    MetierException.ErrorCode.BAD_REQUEST,
                    "Une justification d’au moins 10 caractères est obligatoire pour forcer un prérequis (RM-02)."
            );
        }
    }

    private void verifierPlafondCredits(Etudiant etudiant, Module module) {
        Number creditsActifs = entityManager
                .createNamedQuery(InscriptionPedagogique.SUM_CREDITS_ACTIFS_SEMESTRE, Number.class)
                .setParameter("etudiantId", etudiant.getId())
                .setParameter("semestreId", module.getSemestre().getId())
                .getSingleResult();

        int total = (creditsActifs != null ? creditsActifs.intValue() : 0) + module.getCreditsEcts();
        if (total > MAX_CREDITS_SEMESTRE) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Plafond de " + MAX_CREDITS_SEMESTRE + " crédits ECTS par semestre dépassé (RM-06)."
            );
        }
    }

    private InscriptionResponse versResponse(InscriptionPedagogique i) {
        return new InscriptionResponse(
                i.getId(),
                i.getEtudiant().getId(),
                i.getModule().getId(),
                i.getModule().getCode(),
                i.getStatut(),
                i.getDateReservation(),
                i.getDateValidation(),
                i.isForceeParResponsable(),
                i.getJustificationForcage(),
                i.getVersion()
        );
    }

    private ListeAttenteResponse versListeAttenteResponse(EntreeListeAttente l) {
        return new ListeAttenteResponse(
                l.getId(),
                l.getEtudiant().getId(),
                l.getModule().getId(),
                l.getStatut(),
                l.getDateInscription(),
                l.getDateProposition(),
                l.getDateExpiration()
        );
    }

    private String echapperJson(String valeur) {
        return valeur.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public record ResultatExpirations(int reservationsLiberees, int propositionsExpirees, int nouvellesPropositions) {
    }
}
