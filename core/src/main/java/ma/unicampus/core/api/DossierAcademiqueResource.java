package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ma.unicampus.core.api.dto.DiplomeAnterieurRequest;
import ma.unicampus.core.api.dto.DiplomeAnterieurResponse;
import ma.unicampus.core.api.dto.DossierAcademiqueRequest;
import ma.unicampus.core.api.dto.DossierAcademiqueResponse;
import ma.unicampus.core.api.dto.SanctionRequest;
import ma.unicampus.core.api.dto.SanctionResponse;
import ma.unicampus.core.service.DossierAcademiqueService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/etudiants/{etudiantId}/dossier")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Dossier académique", description = "Gestion du dossier académique, diplômes et sanctions (F-02)")
public class DossierAcademiqueResource {

    @EJB
    private DossierAcademiqueService dossierService;

    @GET
    @Operation(summary = "Consulter le dossier académique d’un étudiant")
    @APIResponse(responseCode = "200", description = "Dossier trouvé")
    @APIResponse(responseCode = "404", description = "Dossier introuvable")
    public DossierAcademiqueResponse consulter(@PathParam("etudiantId") Long etudiantId) {
        return dossierService.trouverParEtudiantId(etudiantId);
    }

    @PUT
    @Operation(summary = "Créer ou mettre à jour le dossier académique d’un étudiant")
    @APIResponse(responseCode = "200", description = "Dossier enregistré")
    @APIResponse(responseCode = "404", description = "Étudiant introuvable")
    @APIResponse(responseCode = "409", description = "Étudiant archivé")
    public DossierAcademiqueResponse enregistrer(@PathParam("etudiantId") Long etudiantId,
                                                 @Valid @NotNull DossierAcademiqueRequest request) {
        return dossierService.creerOuMettreAJour(etudiantId, request);
    }

    @GET
    @Path("/diplomes")
    @Operation(summary = "Lister les diplômes antérieurs")
    public List<DiplomeAnterieurResponse> listerDiplomes(@PathParam("etudiantId") Long etudiantId) {
        return dossierService.listerDiplomes(etudiantId);
    }

    @POST
    @Path("/diplomes")
    @Operation(summary = "Ajouter un diplôme antérieur")
    @APIResponse(responseCode = "201", description = "Diplôme ajouté")
    public Response ajouterDiplome(@PathParam("etudiantId") Long etudiantId,
                                   @Valid @NotNull DiplomeAnterieurRequest request) {
        DiplomeAnterieurResponse created = dossierService.ajouterDiplome(etudiantId, request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @DELETE
    @Path("/diplomes/{diplomeId}")
    @Operation(summary = "Supprimer un diplôme antérieur")
    @APIResponse(responseCode = "204", description = "Diplôme supprimé")
    public Response supprimerDiplome(@PathParam("etudiantId") Long etudiantId,
                                     @PathParam("diplomeId") Long diplomeId) {
        dossierService.supprimerDiplome(etudiantId, diplomeId);
        return Response.noContent().build();
    }

    @GET
    @Path("/sanctions")
    @Operation(summary = "Lister les sanctions d’un dossier")
    public List<SanctionResponse> listerSanctions(@PathParam("etudiantId") Long etudiantId) {
        return dossierService.listerSanctions(etudiantId);
    }

    @POST
    @Path("/sanctions")
    @Operation(summary = "Ajouter une sanction au dossier")
    @APIResponse(responseCode = "201", description = "Sanction ajoutée")
    public Response ajouterSanction(@PathParam("etudiantId") Long etudiantId,
                                    @Valid @NotNull SanctionRequest request) {
        SanctionResponse created = dossierService.ajouterSanction(etudiantId, request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/sanctions/{sanctionId}/desactiver")
    @Operation(summary = "Désactiver (lever) une sanction")
    public SanctionResponse desactiverSanction(@PathParam("etudiantId") Long etudiantId,
                                               @PathParam("sanctionId") Long sanctionId) {
        return dossierService.desactiverSanction(etudiantId, sanctionId);
    }
}
