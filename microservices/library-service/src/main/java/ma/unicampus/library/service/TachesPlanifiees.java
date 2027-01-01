package ma.unicampus.library.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Contrôle toutes les heures ; chaque alerte n'est envoyée qu'une fois. */
@Component
public class TachesPlanifiees {

    private static final Logger LOG = LoggerFactory.getLogger(TachesPlanifiees.class);

    private final PretService prets;
    private final ReservationService reservations;

    public TachesPlanifiees(PretService prets, ReservationService reservations) {
        this.prets = prets;
        this.reservations = reservations;
    }

    @Scheduled(cron = "${unicampus.bibliotheque.controle:0 0 * * * *}", zone = "Africa/Casablanca")
    public void controler() {
        LOG.info("Contrôle bibliothèque : {} alertes de retard, {} réservations expirées",
                prets.alerterRetards(), reservations.expirer());
    }
}
