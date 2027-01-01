package ma.unicampus.tuition.ministere;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;

/**
 * Appel protégé (RM-03) : 3 essais rapprochés, puis le disjoncteur coupe les
 * appels pendant 30 s si le Ministère est en panne. Réglages : application.yml.
 */
@Component
public class MinistereClient {

    private final BourseService ministere;

    public MinistereClient(BourseService ministere) {
        this.ministere = ministere;
    }

    @Retry(name = "ministere")
    @CircuitBreaker(name = "ministere")
    public StatutBourse consulter(String cne, int annee) {
        StatutBourse statut = ministere.consulterBourse(cne, annee);
        if (statut == null) {
            throw new IllegalStateException("Réponse vide du Ministère.");
        }
        return statut;
    }
}
