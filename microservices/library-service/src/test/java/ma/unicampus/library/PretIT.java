package ma.unicampus.library;

import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSConsumer;
import jakarta.jms.JMSContext;
import jakarta.jms.Message;
import ma.unicampus.commun.evenements.EvenementRelais;
import ma.unicampus.library.service.PretService;
import ma.unicampus.library.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** F-16 à F-18 et RM-04 sur PostgreSQL et Artemis embarqué. */
class PretIT extends LibraryIntegrationTest {

    @Autowired
    private PretService prets;
    @Autowired
    private ReservationService reservations;
    @Autowired
    private ConnectionFactory connexions;

    @Test
    void unExemplaireReserveNestJamaisPreteAUnAutre() throws Exception {
        long livre = creerLivre("9780134685991");
        long exemplaire = creerExemplaire(livre, "CB-1");
        long pret = emprunterOk(exemplaire, 1);
        reserver(livre, 2).andExpect(status().isCreated());
        rendre(pret);

        emprunter(exemplaire, 3).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("RM-04")));
        emprunter(exemplaire, 2).andExpect(status().isCreated());
        mvc.perform(avec(get("/api/v1/etudiants/2/reservations"), etudiant(2)))
                .andExpect(jsonPath("$[0].statut").value("HONOREE"));
    }

    @Test
    void reservationSeulementSiIndisponibleEtUneSeuleFois() throws Exception {
        long livre = creerLivre("9780134685991");
        long exemplaire = creerExemplaire(livre, "CB-1");
        reserver(livre, 2).andExpect(status().isConflict());

        emprunterOk(exemplaire, 1);
        reserver(livre, 2).andExpect(status().isCreated());
        reserver(livre, 2).andExpect(status().isConflict());
    }

    @Test
    void uneReservationExpireePasseAuSuivant() throws Exception {
        long livre = creerLivre("9780134685991");
        long pret = emprunterOk(creerExemplaire(livre, "CB-1"), 1);
        reserver(livre, 2);
        reserver(livre, 3);
        rendre(pret);
        jdbc.update("UPDATE reservations SET expire_le = CURRENT_DATE - 2 WHERE statut = 'PRETE'");

        assertThat(reservations.expirer()).isEqualTo(1);
        assertThat(jdbc.queryForList("SELECT statut FROM reservations ORDER BY etudiant_id", String.class))
                .containsExactly("EXPIREE", "PRETE");
    }

    @Test
    void unRetardSuspendPuisLaRegularisationLibere() throws Exception {
        long livre = creerLivre("9780134685991");
        long pret = emprunterOk(creerExemplaire(livre, "CB-1"), 1);
        long autre = creerExemplaire(livre, "CB-2");
        mettreEnRetard(pret, 10);

        emprunter(autre, 1).andExpect(status().isConflict());
        mvc.perform(biblio(put("/api/v1/etudiants/1/regularisation"))).andExpect(status().isConflict());
        rendre(pret);
        mvc.perform(avec(get("/api/v1/etudiants/1/compte"), etudiant(1)))
                .andExpect(jsonPath("$.suspendu").value(true))
                .andExpect(jsonPath("$.penalitesDues").value(50));
        mvc.perform(biblio(put("/api/v1/etudiants/1/regularisation"))).andExpect(status().isOk());
        emprunter(autre, 1).andExpect(status().isCreated());
    }

    @Test
    void lAlerteDeRetardPartUneSeuleFoisSurLeTopic() throws Exception {
        try (JMSContext jms = connexions.createContext();
             JMSConsumer abonne = jms.createConsumer(jms.createTopic(EvenementRelais.TOPIC))) {
            long pret = emprunterOk(creerExemplaire(creerLivre("9780134685991"), "CB-1"), 1);
            mettreEnRetard(pret, 2);

            assertThat(prets.alerterRetards()).isEqualTo(1);
            assertThat(prets.alerterRetards()).isZero();

            Message message = abonne.receive(5000);
            assertThat(message).isNotNull();
            assertThat(message.getStringProperty("eventType")).isEqualTo("RETARD_PRET");
            assertThat(message.getBody(String.class)).contains("\"etudiantId\":1", "\"joursRetard\":2");
        }
    }

    @Test
    void deuxPretsSimultanesDuMemeExemplaireUnSeulReussit() throws Exception {
        long exemplaire = creerExemplaire(creerLivre("9780134685991"), "CB-1");
        try (var fils = Executors.newFixedThreadPool(2)) {
            var resultats = fils.invokeAll(Stream.of(1L, 2L)
                    .<Callable<Integer>>map(e -> () -> emprunter(exemplaire, e).andReturn().getResponse().getStatus())
                    .toList());
            assertThat(new int[]{resultats.get(0).get(), resultats.get(1).get()})
                    .containsExactlyInAnyOrder(201, 409);
        }
    }

    @Test
    void unEtudiantNeVoitQueSesDonnees() throws Exception {
        long livre = creerLivre("9780134685991");
        emprunterOk(creerExemplaire(livre, "CB-1"), 1);
        long reservation = creer("/api/v1/reservations", etudiant(2),
                "{\"ouvrageId\":" + livre + ",\"etudiantId\":2}");

        mvc.perform(avec(get("/api/v1/etudiants/1/prets"), etudiant(1))).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(avec(get("/api/v1/etudiants/1/prets"), etudiant(2))).andExpect(status().isForbidden());
        mvc.perform(avec(get("/api/v1/ouvrages/" + livre + "/prets"), etudiant(1))).andExpect(status().isForbidden());
        mvc.perform(avec(delete("/api/v1/reservations/" + reservation), etudiant(1)))
                .andExpect(status().isForbidden());
        mvc.perform(avec(delete("/api/v1/reservations/" + reservation), etudiant(2)))
                .andExpect(status().isNoContent());
    }

    @Test
    void classementPourLeTableauDeBord() throws Exception {
        long exemplaire = creerExemplaire(creerLivre("9780134685991"), "CB-1");
        rendre(emprunterOk(exemplaire, 1));
        emprunterOk(exemplaire, 2);
        creerExemplaire(creerLivre("9782212678345"), "CB-9");

        mvc.perform(avec(get("/api/v1/statistiques/ouvrages-plus-empruntes"), personnel("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].nombrePrets").value(2));
        mvc.perform(avec(get("/api/v1/statistiques/ouvrages-plus-empruntes?etablissement=FST"), personnel("ADMIN")))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(avec(get("/api/v1/statistiques/ouvrages-plus-empruntes"), etudiant(1)))
                .andExpect(status().isForbidden());
    }

    private ResultActions emprunter(long exemplaire, long etudiant) throws Exception {
        return mvc.perform(json(post("/api/v1/prets"), personnel("BIBLIOTHECAIRE"),
                "{\"exemplaireId\":" + exemplaire + ",\"etudiantId\":" + etudiant + "}"));
    }

    private long emprunterOk(long exemplaire, long etudiant) throws Exception {
        return creer("/api/v1/prets", personnel("BIBLIOTHECAIRE"),
                "{\"exemplaireId\":" + exemplaire + ",\"etudiantId\":" + etudiant + "}");
    }

    private ResultActions reserver(long livre, long etudiant) throws Exception {
        return mvc.perform(json(post("/api/v1/reservations"), etudiant(etudiant),
                "{\"ouvrageId\":" + livre + ",\"etudiantId\":" + etudiant + "}"));
    }

    private void rendre(long pret) throws Exception {
        mvc.perform(biblio(put("/api/v1/prets/" + pret + "/retour"))).andExpect(status().isOk());
    }

    private void mettreEnRetard(long pret, int jours) {
        java.time.LocalDate echeance = java.time.LocalDate.now(java.time.ZoneId.of("Africa/Casablanca")).minusDays(jours);
        jdbc.update("UPDATE prets SET date_emprunt = ?, date_echeance = ? WHERE id = ?",
                echeance.minusDays(14), echeance, pret);
    }
}
