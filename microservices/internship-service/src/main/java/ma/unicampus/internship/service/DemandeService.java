package ma.unicampus.internship.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import ma.unicampus.internship.api.DemandeRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jms.JmsException;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** F-19 : dépôt asynchrone. Une demande impossible à traiter finit dans la DLQ. */
@Service
public class DemandeService {

    public static final String FILE = "stage.demandes";

    private final JmsTemplate jms;
    private final ObjectMapper json;
    private final Validator validateur;
    private final ConventionService conventions;

    public DemandeService(JmsTemplate jms, ObjectMapper json, Validator validateur, ConventionService conventions) {
        this.jms = jms;
        this.json = json;
        this.validateur = validateur;
        this.conventions = conventions;
    }

    public String deposer(DemandeRequest demande) {
        String reference = UUID.randomUUID().toString();
        try {
            jms.convertAndSend(FILE, json.writeValueAsString(demande), message -> {
                message.setStringProperty("reference", reference);
                return message;
            });
        } catch (JmsException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Dépôt momentanément impossible, réessayez plus tard.", e);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        return reference;
    }

    @JmsListener(destination = FILE)
    public void traiter(jakarta.jms.TextMessage message) throws jakarta.jms.JMSException, JsonProcessingException {
        DemandeRequest demande = json.readValue(message.getText(), DemandeRequest.class);
        var erreurs = validateur.validate(demande);
        if (!erreurs.isEmpty()) {
            throw new ConstraintViolationException(erreurs);
        }
        String reference = message.getStringProperty("reference");
        conventions.enregistrer(reference != null ? reference : message.getJMSMessageID(), demande);
    }
}
