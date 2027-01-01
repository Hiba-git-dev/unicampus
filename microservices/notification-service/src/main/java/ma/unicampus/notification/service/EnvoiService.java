package ma.unicampus.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.unicampus.notification.api.NotificationResponse;
import ma.unicampus.notification.domain.Notification;
import ma.unicampus.notification.domain.NotificationRepository;
import ma.unicampus.notification.domain.StatutEnvoi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;

/** F-26 : interface en temps réel, email et SMS simulé, avec nouvelles tentatives. */
@Service
public class EnvoiService {

    /** File lue par le cœur pour pousser la notification sur /ws/notifications. */
    public static final String FILE_TEMPS_REEL = "notifications.temps-reel";

    private static final Logger LOG = LoggerFactory.getLogger(EnvoiService.class);

    private final NotificationRepository notifications;
    private final AnnuaireClient annuaire;
    private final JmsTemplate jms;
    private final JavaMailSender mail;
    private final ObjectMapper json;
    private final Clock horloge;
    private final String expediteur;

    public EnvoiService(NotificationRepository notifications, AnnuaireClient annuaire, JmsTemplate jms,
                        JavaMailSender mail, ObjectMapper json, Clock horloge,
                        @Value("${unicampus.notifications.expediteur:noreply@unicampus.ma}") String expediteur) {
        this.notifications = notifications;
        this.annuaire = annuaire;
        this.jms = jms;
        this.mail = mail;
        this.json = json;
        this.horloge = horloge;
        this.expediteur = expediteur;
    }

    @Scheduled(fixedDelayString = "${unicampus.notifications.delai:2000}")
    public void envoyerEnAttente() {
        notifications.findTop50ByStatutAndProchainEssaiLessThanEqualOrderByDateAsc(
                StatutEnvoi.A_ENVOYER, horloge.instant()).forEach(this::envoyer);
    }

    private void envoyer(Notification n) {
        try {
            if (n.getDestinataire() == null) {
                AnnuaireClient.Contact contact = annuaire.contact(n.getEtudiantId());
                n.adresser(contact.email(), contact.telephone());
            }
            if (!n.isTempsReelEnvoye()) {
                jms.convertAndSend(FILE_TEMPS_REEL, tempsReel(n));
                n.tempsReelEnvoye();
            }
            if (!n.isEmailEnvoye()) {
                envoyerEmail(n);
                n.emailEnvoye();
            }
            if (n.getTelephone() != null) {
                LOG.info("SMS simulé : notification {} ({})", n.getId(), n.getType());
            }
            n.terminer();
        } catch (Exception e) {
            // Les étapes déjà réussies sont mémorisées et ne seront pas refaites.
            n.reporter(horloge.instant());
            LOG.warn("Notification {} reportée : {}", n.getId(), e.getMessage());
        }
        notifications.save(n);
    }

    private void envoyerEmail(Notification n) {
        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(expediteur);
        email.setTo(n.getDestinataire());
        email.setSubject("[UniCampus] " + n.getTitre());
        email.setText(n.getMessage());
        mail.send(email);
    }

    private String tempsReel(Notification n) throws JsonProcessingException {
        return json.writeValueAsString(NotificationResponse.de(n));
    }
}
