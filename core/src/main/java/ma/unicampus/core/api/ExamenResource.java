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
import ma.unicampus.core.api.dto.ExamenDtos.ExamenRequest;
import ma.unicampus.core.api.dto.ExamenDtos.ExamenResponse;
import ma.unicampus.core.service.ExamenService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/examens")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Examens", description = "Planification des examens session normale et rattrapage (F-11)")
public class ExamenResource {

    @EJB
    private ExamenService examenService;

    @POST
    @Operation(summary = "Planifier un examen")
    public Response planifier(@Valid @NotNull ExamenRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(examenService.planifier(request))
                .build();
    }

    @GET
    @Path("/modules/{moduleId}")
    @Operation(summary = "Lister les examens d’un module")
    public List<ExamenResponse> listerParModule(@PathParam("moduleId") Long moduleId) {
        return examenService.listerParModule(moduleId);
    }
}
