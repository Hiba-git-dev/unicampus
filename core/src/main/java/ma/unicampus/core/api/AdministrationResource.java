package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Response;
import ma.unicampus.core.security.Administration;
import ma.unicampus.core.security.Journal;

import java.util.List;

@Path("/administration")
@Produces("application/json")
@Consumes("application/json")
public class AdministrationResource {
    @EJB Administration administration;
    @EJB Journal journal;
    @QueryParam("acteur") String acteur;
    @QueryParam("action") String action;
    @QueryParam("resultat") String resultat;

    @GET @Path("etablissements")
    public List<Administration.Structure> etablissements() { return administration.etablissements(); }

    @PUT @Path("etablissements/{id}")
    public Administration.Structure modifierSite(@PathParam("id") Long id,
            @Valid @NotNull ma.unicampus.core.api.dto.CatalogueDtos.EtablissementRequest d) {
        return administration.etablissement(id, d.code(), d.nom());
    }

    @GET @Path("filieres")
    public List<Administration.Structure> filieres() { return administration.filieres(); }

    @POST @Path("filieres")
    public Response creer(@Valid @NotNull Administration.Donnees d) {
        return Response.status(201).entity(administration.enregistrerFiliere(null, d)).build();
    }

    @PUT @Path("filieres/{id}")
    public Administration.Structure modifier(@PathParam("id") Long id, @Valid @NotNull Administration.Donnees d) {
        return administration.enregistrerFiliere(id, d);
    }

    @POST @Path("delegations")
    public Response deleguer(@Valid @NotNull Administration.Delegation d) {
        return Response.status(201).entity(administration.deleguer(d)).build();
    }

    @GET @Path("audit")
    public List<Journal.Ligne> audit(@QueryParam("avant") Long avant, @DefaultValue("100") @QueryParam("taille") int taille) {
        return journal.lire(avant == null ? Long.MAX_VALUE : avant, taille, new Journal.Filtre(acteur, action, resultat));
    }

    @GET @Path("audit/export")
    public Response exporter(@QueryParam("avant") Long avant) {
        return Response.ok(audit(avant, 1000)).header("Content-Disposition", "attachment; filename=audit.json")
                .header("Cache-Control", "no-store").build();
    }
}
