package ma.unicampus.internship;

import jakarta.jms.JMSContext;
import jakarta.jms.Message;
import ma.unicampus.internship.service.DemandeService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** F-19 à F-21 : file JMS, ordre des étapes et droits. */
class ConventionIT extends StageIntegrationTest {

    private static final LocalDate DEMAIN = LocalDate.now().plusDays(2);

    @Test
    void cycleDeVieComplet() throws Exception {
        long id = stageEnCours();
        noter(id, "ENTREPRISE", "15").andExpect(jsonPath("$.statut").value("EN_COURS"));
        noter(id, "ENTREPRISE", "16").andExpect(status().isConflict());
        noter(id, "ENCADRANT", "14.5").andExpect(jsonPath("$.statut").value("EVALUEE"));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM evenements_sortants WHERE type = 'STAGE_STATUT'",
                Integer.class)).isEqualTo(5);
    }

    @Test
    void lesEtapesNeSeSautentPas() throws Exception {
        long id = deposer(1, DEMAIN);

        noter(id, "ENCADRANT", "12").andExpect(status().isConflict());
        etape(id, "signature", personnel("SCOLARITE"), "{\"signataire\":\"X\"}").andExpect(status().isConflict());
        etape(id, "validation", ENCADRANT, "").andExpect(status().isOk());
        etape(id, "signature", personnel("SCOLARITE"), "{\"signataire\":\"X\"}").andExpect(status().isOk());
        // Le stage commence dans deux jours.
        etape(id, "demarrage", personnel("SCOLARITE"), "").andExpect(status().isConflict());
    }

    @Test
    void droitsParRoleEtParPropriete() throws Exception {
        long id = deposer(1, DEMAIN);
        String autreProf = jeton("ENSEIGNANT", Map.of("email", "autre@unicampus.ma"));

        mvc.perform(json(post("/api/v1/conventions"), etudiant(2), demande(1, DEMAIN)))
                .andExpect(status().isForbidden());
        etape(id, "validation", autreProf, "").andExpect(status().isForbidden());
        etape(id, "validation", etudiant(1), "").andExpect(status().isForbidden());
        mvc.perform(avec(get("/api/v1/conventions/" + id), etudiant(2))).andExpect(status().isForbidden());
        mvc.perform(avec(get("/api/v1/conventions/" + id), autreProf)).andExpect(status().isForbidden());
        mvc.perform(avec(get("/api/v1/conventions/" + id), etudiant(1))).andExpect(status().isOk());
        mvc.perform(avec(get("/api/v1/conventions"), etudiant(1))).andExpect(status().isForbidden());
        mvc.perform(avec(get("/api/v1/conventions/encadrees"), ENCADRANT)).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/v1/conventions")).andExpect(status().isUnauthorized());
    }

    @Test
    void demandeInvalideRefuseeToutDeSuite() throws Exception {
        String datesInversees = demande(1, DEMAIN).replaceAll("\"dateFin\":\"[^\"]+\"", "\"dateFin\":\"2020-01-01\"");

        mvc.perform(json(post("/api/v1/conventions"), etudiant(1), datesInversees))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unMessageInvalideFinitDansLaDlq() throws Exception {
        try (JMSContext jms = connexions.createContext()) {
            jms.createProducer().send(jms.createQueue(DemandeService.FILE), "{\"etudiantId\":1}");

            Message rejete = jms.createConsumer(jms.createQueue("DLQ")).receive(15000);
            assertThat(rejete).isNotNull();
            assertThat(rejete.getBody(String.class)).isEqualTo("{\"etudiantId\":1}");
        }
    }
}
