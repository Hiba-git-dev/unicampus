package ma.unicampus.library;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** F-15 : API du catalogue et contrôle des jetons. */
class CatalogueIT extends LibraryIntegrationTest {

    private static final String ISBN = "9780134685991";
    private static final String LIVRE =
            "{\"isbn\":\"" + ISBN + "\",\"titre\":\"Effective Java\",\"auteur\":\"Joshua Bloch\"}";

    @Test
    void parcoursCompletDuCatalogue() throws Exception {
        long id = creerLivre(ISBN);
        long exemplaire = creerExemplaire(id, "CB-1");

        mvc.perform(json(put("/api/v1/exemplaires/" + exemplaire + "/localisation"), personnel("BIBLIOTHECAIRE"),
                        "{\"etablissementCode\":\"FST\",\"rayon\":\"B2\"}"))
                .andExpect(status().isOk());

        mvc.perform(avec(get("/api/v1/ouvrages/" + id + "/exemplaires"), etudiant(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].statut").value("DISPONIBLE"))
                .andExpect(jsonPath("$[0].etablissementCode").value("FST"))
                .andExpect(jsonPath("$[0].rayon").value("B2"));
    }

    @Test
    void rechercheParTitreAuteurEtEtablissement() throws Exception {
        creerExemplaire(creerLivre(ISBN), "CB-1");

        verifierTotal("", 1);
        verifierTotal("?titre=JAVA&auteur=bloch&etablissement=ENSAM", 1);
        verifierTotal("?titre=python", 0);
        verifierTotal("?etablissement=FST", 0);
        // "%" est cherché tel quel, pas comme un joker SQL.
        verifierTotal("?titre=%25", 0);
    }

    @Test
    void erreursMetier() throws Exception {
        creerLivre(ISBN);
        String biblio = personnel("BIBLIOTHECAIRE");

        mvc.perform(json(post("/api/v1/ouvrages"), biblio, LIVRE)).andExpect(status().isConflict());
        mvc.perform(json(post("/api/v1/ouvrages"), biblio, "{\"isbn\":\"abc\"}")).andExpect(status().isBadRequest());
        mvc.perform(avec(get("/api/v1/ouvrages?size=1000"), etudiant(1))).andExpect(status().isBadRequest());
        mvc.perform(avec(get("/api/v1/ouvrages/999999"), etudiant(1))).andExpect(status().isNotFound());
    }

    @Test
    void refuseSansJetonValide() throws Exception {
        mvc.perform(get("/api/v1/ouvrages")).andExpect(status().isUnauthorized());

        Instant futur = Instant.now().plusSeconds(300);
        refuser(signer(CLE, "ETUDIANT", Map.of(), AUDIENCE, EMETTEUR, Instant.now().minusSeconds(300)));
        refuser(signer(CLE, "ETUDIANT", Map.of(), "autre-api", EMETTEUR, futur));
        refuser(signer(CLE, "ETUDIANT", Map.of(), AUDIENCE, "http://pirate.test", futur));
        refuser(signer(nouvelleCle(), "ETUDIANT", Map.of(), AUDIENCE, EMETTEUR, futur));
    }

    @Test
    void appliqueLesRoles() throws Exception {
        mvc.perform(json(post("/api/v1/ouvrages"), etudiant(1), LIVRE)).andExpect(status().isForbidden());
        mvc.perform(avec(get("/api/v1/ouvrages"), personnel("COMPTABLE"))).andExpect(status().isForbidden());
    }

    @Test
    void santeEtDocumentationPubliques() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("UniCampus Library API"));
    }

    @Test
    void propageLIdentifiantDeCorrelation() throws Exception {
        mvc.perform(get("/actuator/health").header("X-Correlation-Id", "demo-123"))
                .andExpect(header().string("X-Correlation-Id", "demo-123"));
        mvc.perform(get("/actuator/health").header("X-Correlation-Id", "pas valide !"))
                .andExpect(header().string("X-Correlation-Id", org.hamcrest.Matchers.hasLength(36)));
    }

    private void verifierTotal(String criteres, int total) throws Exception {
        mvc.perform(avec(MockMvcRequestBuilders.get(URI.create("/api/v1/ouvrages" + criteres)), etudiant(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(total));
    }

    private void refuser(String jeton) throws Exception {
        mvc.perform(avec(get("/api/v1/ouvrages"), jeton)).andExpect(status().isUnauthorized());
    }
}
