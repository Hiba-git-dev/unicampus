package ma.unicampus.core.api;

import jakarta.ejb.EJB;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Response;
import ma.unicampus.core.api.dto.ExamenDtos.DeliberationResponse;
import ma.unicampus.core.service.DeliberationService;
import ma.unicampus.core.service.DocumentPdfService;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/documents")
@Produces("application/pdf")
@Tag(name = "Documents PDF", description = "Relevés de notes et attestations de scolarité en PDF (F-14)")
public class DocumentPdfResource {

    @EJB
    private DocumentPdfService documentPdfService;

    @EJB
    private DeliberationService deliberationService;

    @GET
    @Path("/etudiants/{etudiantId}/attestation")
    @Operation(summary = "Télécharger l’attestation de scolarité en PDF")
    public Response telechargerAttestation(@PathParam("etudiantId") Long etudiantId) {
        byte[] pdf = documentPdfService.genererAttestationScolarite(etudiantId);
        return Response.ok(pdf, "application/pdf")
                .header("Content-Disposition", "attachment; filename=\"attestation-" + etudiantId + ".pdf\"")
                .build();
    }

    @GET
    @Path("/etudiants/{etudiantId}/semestres/{semestreId}/releve")
    @Operation(summary = "Télécharger le relevé de notes d’un semestre en PDF")
    public Response telechargerReleve(@PathParam("etudiantId") Long etudiantId,
                                      @PathParam("semestreId") Long semestreId) {
        DeliberationResponse delib = deliberationService.consulter(etudiantId, semestreId);
        byte[] pdf = documentPdfService.genererReleveNotes(etudiantId, delib);
        return Response.ok(pdf, "application/pdf")
                .header("Content-Disposition", "attachment; filename=\"releve-" + etudiantId + "-S" + semestreId + ".pdf\"")
                .build();
    }
}
