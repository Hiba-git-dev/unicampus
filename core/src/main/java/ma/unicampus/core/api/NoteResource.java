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
import ma.unicampus.core.api.dto.ExamenDtos.NoteRequest;
import ma.unicampus.core.api.dto.ExamenDtos.NoteResponse;
import ma.unicampus.core.service.NoteService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/notes")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Notes", description = "Saisie des notes avec contrôles RM-02 et RM-06 (F-12)")
public class NoteResource {

    @EJB
    private NoteService noteService;

    @POST
    @Operation(summary = "Saisir ou mettre à jour une note")
    public Response saisir(@Valid @NotNull NoteRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(noteService.saisir(request))
                .build();
    }

    @GET
    @Path("/etudiants/{etudiantId}/semestres/{semestreId}")
    @Operation(summary = "Lister les notes d’un étudiant pour un semestre")
    public List<NoteResponse> lister(@PathParam("etudiantId") Long etudiantId,
                                     @PathParam("semestreId") Long semestreId) {
        return noteService.listerParEtudiantEtSemestre(etudiantId, semestreId);
    }
}
