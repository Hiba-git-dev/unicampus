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
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ma.unicampus.core.api.dto.EvenementHistoriqueRequest;
import ma.unicampus.core.api.dto.EvenementHistoriqueResponse;
import ma.unicampus.core.domain.TypeEvenementHistorique;
import ma.unicampus.core.service.HistoriqueService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/etudiants/{etudiantId}/historique")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Historique étudiant", description = "Historique chronologique des inscriptions, notes, absences et stages (F-03)")
public class HistoriqueResource {

    @EJB
    private HistoriqueService historiqueService;

    @GET
    @Operation(summary = "Consulter l’historique chronologique d’un étudiant")
    @APIResponse(responseCode = "200", description = "Historique retourné")
    @APIResponse(responseCode = "404", description = "Étudiant introuvable")
    public List<EvenementHistoriqueResponse> lister(@PathParam("etudiantId") Long etudiantId,
                                                    @QueryParam("type") TypeEvenementHistorique type) {
        return historiqueService.lister(etudiantId, type);
    }

    @POST
    @Operation(summary = "Enregistrer un événement dans l’historique de l’étudiant")
    @APIResponse(responseCode = "201", description = "Événement enregistré")
    @APIResponse(responseCode = "404", description = "Étudiant introuvable")
    public Response enregistrer(@PathParam("etudiantId") Long etudiantId,
                                @Valid @NotNull EvenementHistoriqueRequest request) {
        EvenementHistoriqueResponse created = historiqueService.enregistrer(etudiantId, request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }
}
