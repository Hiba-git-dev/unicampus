package ma.unicampus.core.service;

import jakarta.ejb.Asynchronous;
import jakarta.ejb.EJB;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.domain.Semestre;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@Singleton
public class RappelScheduler {

    private static final Logger LOGGER = Logger.getLogger(RappelScheduler.class.getName());

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    @EJB
    private InscriptionService inscriptionService;

    @EJB
    private EvenementMetierPublisher eventPublisher;

    @Schedule(minute = "*/5", hour = "*", persistent = false)
    public void executerExpirationsRM01() {
        InscriptionService.ResultatExpirations res = inscriptionService.traiterExpirations(Instant.now());
        if (res.reservationsLiberees() > 0 || res.propositionsExpirees() > 0) {
            LOGGER.log(Level.INFO,
                    "RM-01 exécuté : {0} réservations libérées, {1} propositions expirées, {2} nouvelles propositions.",
                    new Object[]{res.reservationsLiberees(), res.propositionsExpirees(), res.nouvellesPropositions()});
        }
    }

    @Schedule(hour = "8", minute = "0", persistent = false)
    public void executerRappelsInscription() {
        LocalDate aujourdhui = LocalDate.now();
        List<Semestre> semestres = entityManager
                .createNamedQuery(Semestre.FIND_INSCRIPTIONS_ECHUES_ENTRE, Semestre.class)
                .setParameter("debut", aujourdhui)
                .setParameter("fin", aujourdhui.plusDays(3))
                .getResultList();

        for (Semestre semestre : semestres) {
            String destinataire = semestre.getFiliere() != null
                    && semestre.getFiliere().getResponsable() != null
                    && semestre.getFiliere().getResponsable().getEmail() != null
                    ? ",\"destinataire\":\""
                        + semestre.getFiliere().getResponsable().getEmail().replace("\\", "\\\\").replace("\"", "\\\"")
                        + "\""
                    : "";
            envoyerRappelAsynchrone(
                    "RAPPEL_INSCRIPTION",
                    "{\"semestreId\":" + semestre.getId()
                            + ",\"code\":\"" + semestre.getCode()
                            + "\",\"echeance\":\"" + semestre.getDateEcheanceInscription() + "\""
                            + destinataire + "}"
            );
        }
    }

    @Asynchronous
    public void envoyerRappelAsynchrone(String type, String payloadJson) {
        eventPublisher.publier(type, payloadJson);
    }
}
