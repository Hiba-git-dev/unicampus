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
import ma.unicampus.core.api.dto.CatalogueDtos.EtablissementRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.GroupeRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.ModuleRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.ModuleResponse;
import ma.unicampus.core.api.dto.CatalogueDtos.SalleRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.SalleResponse;
import ma.unicampus.core.api.dto.CatalogueDtos.SemestreRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.SemestreResponse;
import ma.unicampus.core.service.CatalogueService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/catalogue")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Catalogue académique", description = "Établissements, semestres, modules, groupes et salles (F-06)")
public class CatalogueResource {

    @EJB
    private CatalogueService catalogueService;

    @POST
    @Path("/etablissements")
    @Operation(summary = "Créer un établissement")
    public Response creerEtablissement(@Valid @NotNull EtablissementRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(catalogueService.creerEtablissement(request))
                .build();
    }

    @POST
    @Path("/semestres")
    @Operation(summary = "Créer un semestre")
    public Response creerSemestre(@Valid @NotNull SemestreRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(catalogueService.creerSemestre(request))
                .build();
    }

    @GET
    @Path("/filieres/{filiereId}/semestres")
    @Operation(summary = "Lister les semestres d’une filière")
    public List<SemestreResponse> listerSemestres(@PathParam("filiereId") Long filiereId) {
        return catalogueService.listerSemestresParFiliere(filiereId);
    }

    @POST
    @Path("/modules")
    @Operation(summary = "Créer un module (avec prérequis optionnels)")
    public Response creerModule(@Valid @NotNull ModuleRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(catalogueService.creerModule(request))
                .build();
    }

    @GET
    @Path("/semestres/{semestreId}/modules")
    @Operation(summary = "Lister les modules d’un semestre")
    public List<ModuleResponse> listerModules(@PathParam("semestreId") Long semestreId) {
        return catalogueService.listerModulesParSemestre(semestreId);
    }

    @POST
    @Path("/groupes")
    @Operation(summary = "Créer un groupe")
    public Response creerGroupe(@Valid @NotNull GroupeRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(catalogueService.creerGroupe(request))
                .build();
    }

    @POST
    @Path("/salles")
    @Operation(summary = "Créer une salle")
    public Response creerSalle(@Valid @NotNull SalleRequest request) {
        return Response.status(Response.Status.CREATED)
                .entity(catalogueService.creerSalle(request))
                .build();
    }

    @GET
    @Path("/salles")
    @Operation(summary = "Lister toutes les salles")
    public List<SalleResponse> listerSalles() {
        return catalogueService.listerSalles();
    }
}
