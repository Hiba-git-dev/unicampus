package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionRequest;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionResponse;
import ma.unicampus.core.service.InscriptionService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.time.Instant;
import java.util.List;

@Path("/inscriptions")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Inscriptions pédagogiques", description = "Inscriptions, liste d’attente et règles RM-01, RM-02, RM-06, RM-07 (F-07, F-09)")
public class InscriptionResource {

    @EJB
    private InscriptionService inscriptionService;

    @POST
    @Operation(summary = "Inscrire un étudiant à un module (réservation)")
    @APIResponse(responseCode = "201", description = "Inscription réservée")
    @APIResponse(responseCode = "409", description = "Prérequis manquants, plafond 36 crédits ou module complet / concurrence RM-07")
    public Response inscrire(@Valid @NotNull InscriptionRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(inscriptionService.inscrire(request))
                .build();
    }

    @PUT
    @Path("/{id}/valider")
    @Operation(summary = "Valider une inscription réservée avant expiration des 48 h")
    public InscriptionResponse valider(@PathParam("id") Long id) {
        return inscriptionService.validerInscription(id, Instant.now());
    }

    @GET
    @Path("/etudiants/{etudiantId}")
    @Operation(summary = "Lister les inscriptions d’un étudiant")
    public List<InscriptionResponse> listerParEtudiant(@PathParam("etudiantId") Long etudiantId) {
        return inscriptionService.listerParEtudiant(etudiantId);
    }

    @POST
    @Path("/liste-attente")
    @Operation(summary = "Ajouter un étudiant à la liste d’attente d’un module optionnel complet")
    public Response rejoindreListeAttente(@QueryParam("etudiantId") Long etudiantId,
                                          @QueryParam("moduleId") Long moduleId) {
        return Response.status(Response.Status.CREATED)
                .entity(inscriptionService.ajouterListeAttente(etudiantId, moduleId, Instant.now()))
                .build();
    }

    @PUT
    @Path("/liste-attente/{entreeId}/accepter")
    @Operation(summary = "Accepter une place proposée depuis la liste d’attente (délai 24 h)")
    public InscriptionResponse accepterProposition(@PathParam("entreeId") Long entreeId) {
        return inscriptionService.accepterProposition(entreeId, Instant.now());
    }
}
