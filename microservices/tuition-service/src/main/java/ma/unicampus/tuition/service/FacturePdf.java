package ma.unicampus.tuition.service;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import ma.unicampus.tuition.domain.Echeance;
import ma.unicampus.tuition.domain.Facture;
import ma.unicampus.tuition.domain.StatutFacture;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

/** Facture en PDF (F-24), avec la même bibliothèque que le cœur. */
final class FacturePdf {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private FacturePdf() {
    }

    static byte[] generer(Facture f) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        Font titre = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        try (Document document = new Document()) {
            PdfWriter.getInstance(document, sortie);
            document.open();
            document.add(new Paragraph("UniCampus - Facture " + f.getNumero(), titre));
            document.add(new Paragraph("Date : " + f.getDateCreation().format(DATE)));
            document.add(new Paragraph("Étudiant n°" + f.getEtudiantId() + " - CNE " + f.getCne()));
            document.add(new Paragraph("Filière : " + f.getFiliereCode() + " - Année " + f.getAnnee() + "-"
                    + (f.getAnnee() + 1)));
            if (f.getStatut() == StatutFacture.EN_ATTENTE_MINISTERE) {
                document.add(new Paragraph("Montant provisoire : réponse du Ministère en attente."));
            }

            PdfPTable montants = tableau(2);
            ligne(montants, "Frais de scolarité", f.getMontantBrut() + " MAD");
            ligne(montants, "Réduction bourse", "-" + f.getReduction() + " MAD");
            ligne(montants, "Net à payer", f.getMontantNet() + " MAD");
            ligne(montants, "Déjà payé", f.getPaye() + " MAD");
            ligne(montants, "Reste à payer", f.getReste() + " MAD");
            document.add(montants);

            if (!f.getEcheances().isEmpty()) {
                document.add(new Paragraph("Échéancier"));
                PdfPTable echeancier = tableau(3);
                ligne(echeancier, "Date", "Montant", "Reste");
                for (Echeance e : f.getEcheances()) {
                    ligne(echeancier, e.getDate().format(DATE), e.getMontant() + " MAD", f.resteSur(e) + " MAD");
                }
                document.add(echeancier);
            }
        }
        return sortie.toByteArray();
    }

    private static PdfPTable tableau(int colonnes) {
        PdfPTable table = new PdfPTable(colonnes);
        table.setWidthPercentage(100);
        table.setSpacingBefore(12);
        table.setSpacingAfter(12);
        return table;
    }

    private static void ligne(PdfPTable table, String... cellules) {
        for (String cellule : cellules) {
            table.addCell(cellule);
        }
    }
}
