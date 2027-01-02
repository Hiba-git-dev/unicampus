package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.interceptor.Interceptors;
import ma.unicampus.core.security.Audit;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.ExamenDtos.DecisionModuleResponse;
import ma.unicampus.core.api.dto.ExamenDtos.DeliberationResponse;
import ma.unicampus.core.domain.Etudiant;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;

@Stateless
@RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
@Interceptors(Audit.class)
public class DocumentPdfService {

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    public byte[] genererReleveNotes(Long etudiantId, DeliberationResponse deliberation) {
        Etudiant etudiant = entityManager.find(Etudiant.class, etudiantId);
        if (etudiant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titreFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);

            Paragraph titre = new Paragraph("RELEVÉ DE NOTES — UNICAMPUS", titreFont);
            titre.setAlignment(Element.ALIGN_CENTER);
            titre.setSpacingAfter(16);
            doc.add(titre);

            doc.add(new Paragraph("Étudiant : " + etudiant.getNom() + " " + etudiant.getPrenom()));
            doc.add(new Paragraph("CNE : " + etudiant.getCne() + " | CIN : " + etudiant.getCin()));
            doc.add(new Paragraph("Filière : " + etudiant.getFiliere().getNom()));
            doc.add(new Paragraph("Semestre : " + deliberation.semestreCode()));
            doc.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            ajouterCelluleEntete(table, "Code", boldFont);
            ajouterCelluleEntete(table, "Module", boldFont);
            ajouterCelluleEntete(table, "Note /20", boldFont);
            ajouterCelluleEntete(table, "Coef.", boldFont);
            ajouterCelluleEntete(table, "Décision", boldFont);

            for (DecisionModuleResponse d : deliberation.detailsModules()) {
                table.addCell(d.moduleCode());
                table.addCell(d.intitule());
                table.addCell(String.format("%.2f", d.noteRetenue()));
                table.addCell(String.format("%.1f", d.coefficient()));
                table.addCell(d.decision().name());
            }
            doc.add(table);

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Moyenne générale : " + String.format("%.2f / 20", deliberation.moyenneGenerale()), boldFont));
            doc.add(new Paragraph("Décision finale : " + deliberation.decision().name(), boldFont));
            doc.add(new Paragraph("Fait le : " + LocalDate.now()));

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erreur lors de la génération du relevé PDF.", e);
        }
    }

    public byte[] genererAttestationScolarite(Long etudiantId) {
        Etudiant etudiant = entityManager.find(Etudiant.class, etudiantId);
        if (etudiant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titreFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Paragraph titre = new Paragraph("ATTESTATION DE SCOLARITÉ — UNICAMPUS", titreFont);
            titre.setAlignment(Element.ALIGN_CENTER);
            titre.setSpacingAfter(20);
            doc.add(titre);

            doc.add(new Paragraph("Le service de scolarité atteste que :"));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Nom et prénom : " + etudiant.getNom() + " " + etudiant.getPrenom()));
            doc.add(new Paragraph("CNE : " + etudiant.getCne()));
            doc.add(new Paragraph("CIN : " + etudiant.getCin()));
            doc.add(new Paragraph("Filière : " + etudiant.getFiliere().getNom()
                    + " (" + etudiant.getFiliere().getCode() + ")"));
            doc.add(new Paragraph("Statut : " + (etudiant.isArchive() ? "Archivé" : "Régulièrement inscrit")));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("La présente attestation est délivrée à l’intéressé(e) pour servir et valoir ce que de droit."));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Fait le : " + LocalDate.now()));

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erreur lors de la génération de l’attestation PDF.", e);
        }
    }

    private void ajouterCelluleEntete(PdfPTable table, String texte, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texte, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }
}
