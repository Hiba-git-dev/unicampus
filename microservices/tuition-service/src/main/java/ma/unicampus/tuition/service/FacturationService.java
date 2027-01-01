package ma.unicampus.tuition.service;

import ma.unicampus.tuition.api.dto.FactureRequest;
import ma.unicampus.tuition.api.dto.FactureResponse;
import ma.unicampus.tuition.domain.StatutFacture;
import ma.unicampus.tuition.ministere.MinistereClient;
import ma.unicampus.tuition.ministere.StatutBourse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * RM-03. Volontairement sans transaction : aucune connexion à la base n'est
 * gardée ouverte pendant l'appel SOAP, qui peut être lent.
 */
@Service
public class FacturationService {

    private static final Logger LOG = LoggerFactory.getLogger(FacturationService.class);

    private final FactureService factures;
    private final MinistereClient ministere;

    public FacturationService(FactureService factures, MinistereClient ministere) {
        this.factures = factures;
        this.ministere = ministere;
    }

    public FactureResponse facturer(FactureRequest requete) {
        FactureResponse facture = factures.creer(requete);
        if (facture.statut() == StatutFacture.EN_ATTENTE_MINISTERE) {
            calculer(facture.id(), requete.cne(), requete.annee());
        }
        return factures.trouver(facture.id());
    }

    @Scheduled(fixedDelayString = "${unicampus.frais.recalcul:60000}", initialDelayString = "${unicampus.frais.recalcul:60000}")
    public void recalculer() {
        for (Long id : factures.enAttenteMinistere()) {
            if (!calculer(id, factures.cne(id), factures.trouver(id).annee())) {
                return; // Toujours en panne : inutile d'essayer les suivantes.
            }
        }
    }

    @Scheduled(cron = "${unicampus.frais.controle-impayes:0 0 * * * *}", zone = "Africa/Casablanca")
    public void controlerImpayes() {
        LOG.info("Contrôle des frais : {} nouvelles échéances impayées signalées", factures.signalerImpayes());
    }

    private boolean calculer(Long id, String cne, int annee) {
        StatutBourse statut;
        try {
            statut = ministere.consulter(cne, annee);
        } catch (RuntimeException e) {
            LOG.warn("Ministère indisponible, facture {} en attente : {}", id, e.getMessage());
            return false;
        }
        factures.appliquerBourse(id, statut);
        return true;
    }
}
