package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;

import jakarta.ejb.EJB;
import jakarta.ejb.Remove;
import jakarta.ejb.Stateful;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionRequest;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionResponse;
import ma.unicampus.core.api.dto.InscriptionDtos.WizardEtapeResponse;

import java.util.ArrayList;
import java.util.List;

@Stateful
@RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
public class InscriptionWizardBean {

    @EJB
    private InscriptionService inscriptionService;

    private Long etudiantId;
    private Long filiereId;
    private Long semestreId;
    private final List<Long> modulesOptionnels = new ArrayList<>();
    private String etape = "INITIAL";

    public WizardEtapeResponse demarrer(Long etudiantId) {
        this.etudiantId = etudiantId;
        this.filiereId = null;
        this.semestreId = null;
        this.modulesOptionnels.clear();
        this.etape = "CHOIX_FILIERE";
        return etat();
    }

    public WizardEtapeResponse choisirFiliere(Long filiereId) {
        verifierDemarre();
        this.filiereId = filiereId;
        this.etape = "CHOIX_SEMESTRE";
        return etat();
    }

    public WizardEtapeResponse choisirSemestre(Long semestreId) {
        if (this.filiereId == null) {
            throw new MetierException(MetierException.ErrorCode.BAD_REQUEST, "Veuillez d’abord choisir une filière.");
        }
        this.semestreId = semestreId;
        this.etape = "CHOIX_MODULES";
        return etat();
    }

    public WizardEtapeResponse ajouterModuleOptionnel(Long moduleId) {
        if (this.semestreId == null) {
            throw new MetierException(MetierException.ErrorCode.BAD_REQUEST, "Veuillez d’abord choisir un semestre.");
        }
        if (!modulesOptionnels.contains(moduleId)) {
            modulesOptionnels.add(moduleId);
        }
        return etat();
    }

    public WizardEtapeResponse retirerModuleOptionnel(Long moduleId) {
        modulesOptionnels.remove(moduleId);
        return etat();
    }

    @Remove
    public List<InscriptionResponse> valider() {
        verifierDemarre();
        if (semestreId == null || modulesOptionnels.isEmpty()) {
            throw new MetierException(
                    MetierException.ErrorCode.BAD_REQUEST,
                    "Veuillez sélectionner au moins un module avant de valider."
            );
        }
        List<InscriptionResponse> resultats = new ArrayList<>();
        for (Long moduleId : modulesOptionnels) {
            resultats.add(inscriptionService.inscrire(new InscriptionRequest(etudiantId, moduleId, false, null)));
        }
        this.etape = "VALIDEE";
        return resultats;
    }

    public WizardEtapeResponse etat() {
        return new WizardEtapeResponse(etudiantId, filiereId, semestreId, List.copyOf(modulesOptionnels), etape);
    }

    private void verifierDemarre() {
        if (etudiantId == null) {
            throw new MetierException(MetierException.ErrorCode.BAD_REQUEST, "L’assistant d’inscription n’est pas démarré.");
        }
    }
}
