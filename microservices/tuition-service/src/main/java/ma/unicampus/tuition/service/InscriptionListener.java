package ma.unicampus.tuition.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import ma.unicampus.commun.erreurs.ConflitException;
import ma.unicampus.commun.evenements.EvenementRelais;
import ma.unicampus.tuition.api.dto.FactureRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/** F-22 : l'inscription administrative déclenche la facture. */
@Component
public class InscriptionListener {

    private static final Logger LOG = LoggerFactory.getLogger(InscriptionListener.class);

    private final FacturationService facturation;
    private final ObjectMapper json;
    private final Validator validateur;

    public InscriptionListener(FacturationService facturation, ObjectMapper json, Validator validateur) {
        this.facturation = facturation;
        this.json = json.copy().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        this.validateur = validateur;
    }

    @JmsListener(destination = EvenementRelais.TOPIC, subscription = "tuition-service",
            selector = "eventType = 'ETUDIANT_INSCRIT'", containerFactory = "topicDurable")
    public void inscrit(String corps) throws JsonProcessingException {
        FactureRequest requete = json.readValue(corps, FactureRequest.class);
        var erreurs = validateur.validate(requete);
        if (!erreurs.isEmpty()) {
            throw new ConstraintViolationException(erreurs);
        }
        try {
            facturation.facturer(requete);
        } catch (ConflitException e) {
            LOG.info("Étudiant {} déjà facturé pour {}", requete.etudiantId(), requete.annee());
        }
    }
}
