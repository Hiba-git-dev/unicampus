package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ma.unicampus.core.api.dto.CatalogueDtos.SeanceRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.SeanceResponse;
import ma.unicampus.core.service.PlanningService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/planning")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Emplois du temps", description = "Planification des séances et détection des conflits (F-08, RM-06)")
public class PlanningResource {

    @EJB
    private PlanningService planningService;

    @POST
    @Path("/seances")
    @Operation(summary = "Planifier une séance avec détection des conflits et plafond 24h/semaine")
    @APIResponse(responseCode = "201", description = "Séance planifiée")
    @APIResponse(responseCode = "409", description = "Conflit salle/enseignant/groupe, capacité insuffisante ou > 24h/semaine")
    public Response planifier(@Valid @NotNull SeanceRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(planningService.planifierSeance(request))
                .build();
    }

    @GET
    @Path("/groupes/{groupeId}/seances")
    @Operation(summary = "Consulter l’emploi du temps d’un groupe")
    public List<SeanceResponse> listerParGroupe(@PathParam("groupeId") Long groupeId) {
        return planningService.listerSeancesParGroupe(groupeId);
    }
}
