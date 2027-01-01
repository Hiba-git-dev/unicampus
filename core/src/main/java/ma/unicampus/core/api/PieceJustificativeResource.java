package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import ma.unicampus.core.api.dto.PieceJustificativeResponse;
import ma.unicampus.core.domain.TypePieceJustificative;
import ma.unicampus.core.service.PieceJustificativeService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/etudiants/{etudiantId}/pieces")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Pièces justificatives", description = "Dépôt sécurisé et téléchargement des pièces justificatives (F-04, S-15)")
public class PieceJustificativeResource {

    @EJB
    private PieceJustificativeService pieceService;

    @GET
    @Operation(summary = "Lister les pièces justificatives d’un étudiant")
    public List<PieceJustificativeResponse> lister(@PathParam("etudiantId") Long etudiantId) {
        return pieceService.lister(etudiantId);
    }

    @POST
    @Consumes({"application/pdf", "image/jpeg", "image/png", MediaType.APPLICATION_OCTET_STREAM})
    @Operation(summary = "Déposer une pièce justificative (PDF, JPG ou PNG, 10 Mo max)")
    @APIResponse(responseCode = "201", description = "Pièce enregistrée hors base")
    @APIResponse(responseCode = "400", description = "Fichier vide ou type absent")
    @APIResponse(responseCode = "413", description = "Taille supérieure à 10 Mo")
    @APIResponse(responseCode = "415", description = "Format de fichier non autorisé")
    public Response deposer(@PathParam("etudiantId") Long etudiantId,
                            @QueryParam("type") TypePieceJustificative type,
                            @HeaderParam("X-Filename") String nomOriginal,
                            byte[] contenu) {
        PieceJustificativeResponse created = pieceService.deposer(etudiantId, type, nomOriginal, contenu);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @GET
    @Path("/{pieceId}/telecharger")
    @Produces({"application/pdf", "image/jpeg", "image/png", MediaType.APPLICATION_OCTET_STREAM})
    @Operation(summary = "Télécharger une pièce justificative")
    @APIResponse(responseCode = "200", description = "Fichier retourné")
    @APIResponse(responseCode = "404", description = "Pièce introuvable")
    public Response telecharger(@PathParam("etudiantId") Long etudiantId,
                                @PathParam("pieceId") Long pieceId) {
        PieceJustificativeService.ContenuPiece piece = pieceService.telecharger(etudiantId, pieceId);
        return Response.ok(piece.contenu(), piece.typeMime())
                .header("Content-Disposition", "attachment; filename=\"" + piece.nomOriginal() + "\"")
                .build();
    }

    @DELETE
    @Path("/{pieceId}")
    @Operation(summary = "Supprimer une pièce justificative")
    @APIResponse(responseCode = "204", description = "Pièce supprimée")
    public Response supprimer(@PathParam("etudiantId") Long etudiantId,
                              @PathParam("pieceId") Long pieceId) {
        pieceService.supprimer(etudiantId, pieceId);
        return Response.noContent().build();
    }
}
