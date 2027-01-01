package ma.unicampus.tuition.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Carte simulée refusée : HTTP 402. */
public class PaiementRefuseException extends ResponseStatusException {

    public PaiementRefuseException() {
        super(HttpStatus.PAYMENT_REQUIRED, "Paiement refusé par la banque simulée.");
    }
}
