package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import ma.unicampus.core.api.dto.EtudiantRequest;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.EtudiantSearchCriteria;
import ma.unicampus.core.api.dto.PageResponse;
import ma.unicampus.core.service.EtudiantService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.net.URI;

@Path("/etudiants")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Étudiants", description = "Gestion administrative des étudiants (F-01)")
public class EtudiantResource {

    @EJB
    private EtudiantService etudiantService;

    @Context
    private UriInfo uriInfo;

    @GET
    @Operation(summary = "Rechercher des étudiants avec filtres multicritères et pagination (F-05)")
    @APIResponse(responseCode = "200", description = "Page d’étudiants retournée")
    public PageResponse<EtudiantResponse> rechercher(
            @QueryParam("nom") String nom,
            @QueryParam("cne") String cne,
            @QueryParam("filiereId") Long filiereId,
            @QueryParam("promotion") String promotion,
            @QueryParam("statut") EtudiantSearchCriteria.StatutEtudiant statut,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size
    ) {
        EtudiantSearchCriteria criteria = new EtudiantSearchCriteria();
        criteria.setNom(nom);
        criteria.setCne(cne);
        criteria.setFiliereId(filiereId);
        criteria.setPromotion(promotion);
        criteria.setStatut(statut);
        criteria.setPage(page);
        criteria.setSize(size);
        return etudiantService.rechercher(criteria);
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Consulter un étudiant par son identifiant")
    @APIResponse(responseCode = "200", description = "Étudiant trouvé")
    @APIResponse(responseCode = "404", description = "Étudiant introuvable")
    public EtudiantResponse trouverParId(@PathParam("id") Long id) {
        return etudiantService.trouverParId(id);
    }

    @POST
    @Operation(summary = "Créer un étudiant")
    @APIResponse(responseCode = "201", description = "Étudiant créé")
    @APIResponse(responseCode = "400", description = "Données invalides ou filière inexistante")
    @APIResponse(responseCode = "409", description = "CIN, CNE ou email déjà utilisé")
    public Response creer(@Valid @NotNull EtudiantRequest request) {
        EtudiantResponse etudiant = etudiantService.creer(request);
        URI location = uriInfo.getAbsolutePathBuilder()
                .path(etudiant.getId().toString())
                .build();
        return Response.created(location).entity(etudiant).build();
    }

    @PUT
    @Path("/{id}")
    @Operation(summary = "Modifier un étudiant actif")
    @APIResponse(responseCode = "200", description = "Étudiant modifié")
    @APIResponse(responseCode = "400", description = "Données invalides ou filière inexistante")
    @APIResponse(responseCode = "404", description = "Étudiant introuvable")
    @APIResponse(responseCode = "409", description = "Étudiant archivé ou conflit d’unicité")
    public EtudiantResponse modifier(@PathParam("id") Long id, @Valid @NotNull EtudiantRequest request) {
        return etudiantService.modifier(id, request);
    }

    @PUT
    @Path("/{id}/archiver")
    @Operation(summary = "Archiver un étudiant sans le supprimer")
    @APIResponse(responseCode = "200", description = "Étudiant archivé")
    @APIResponse(responseCode = "404", description = "Étudiant introuvable")
    public EtudiantResponse archiver(@PathParam("id") Long id) {
        return etudiantService.archiver(id);
    }
}
