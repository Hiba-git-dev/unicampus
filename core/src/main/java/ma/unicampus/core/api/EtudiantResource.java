package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import ma.unicampus.core.api.dto.EtudiantRequest;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.service.EtudiantService;

import java.net.URI;

@Path("/etudiants")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class EtudiantResource {

    @EJB
    private EtudiantService etudiantService;

    @Context
    private UriInfo uriInfo;

    @POST
    public Response creer(@Valid @NotNull EtudiantRequest request) {
        EtudiantResponse etudiant = etudiantService.creer(request);
        URI location = uriInfo.getAbsolutePathBuilder()
                .path(etudiant.getId().toString())
                .build();
        return Response.created(location).entity(etudiant).build();
    }

    @PUT
    @Path("/{id}")
    public EtudiantResponse modifier(@PathParam("id") Long id, @Valid @NotNull EtudiantRequest request) {
        return etudiantService.modifier(id, request);
    }

    @PUT
    @Path("/{id}/archiver")
    public EtudiantResponse archiver(@PathParam("id") Long id) {
        return etudiantService.archiver(id);
    }
}
