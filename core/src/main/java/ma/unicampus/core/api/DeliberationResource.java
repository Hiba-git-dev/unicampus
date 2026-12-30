package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import ma.unicampus.core.api.dto.ExamenDtos.DeliberationResponse;
import ma.unicampus.core.service.DeliberationService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/deliberations")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Délibérations", description = "Calcul des moyennes, compensation et décisions (F-13)")
public class DeliberationResource {

    @EJB
    private DeliberationService deliberationService;

    @POST
    @Path("/etudiants/{etudiantId}/semestres/{semestreId}")
    @Operation(summary = "Exécuter la délibération d’un étudiant sur un semestre")
    public DeliberationResponse deliberer(@PathParam("etudiantId") Long etudiantId,
                                          @PathParam("semestreId") Long semestreId) {
        return deliberationService.deliberer(etudiantId, semestreId);
    }
}
