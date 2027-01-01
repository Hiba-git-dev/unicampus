package ma.unicampus.core.web.dashboard;

import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/** Export dashboard F-32 : CSV compatible Excel et PDF. */
public final class DashboardExport {

    private DashboardExport() {
    }

    public static byte[] csv(DashboardService.Indicateurs indicateurs) {
        StringBuilder csv = new StringBuilder("Indicateur;Valeur\n");
        for (var taux : indicateurs.tauxParModule()) {
            csv.append("Taux de réussite ").append(echapper(taux.moduleCode()))
                    .append(';').append(taux.taux()).append("%\n");
        }
        for (var salle : indicateurs.occupationSalles()) {
            csv.append("Séances salle ").append(echapper(salle.salleCode()))
                    .append(';').append(salle.seances()).append('\n');
        }
        csv.append("Absences;").append(indicateurs.absences()).append('\n');
        csv.append("Absences justifiées;").append(indicateurs.absencesJustifiees()).append('\n');
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static byte[] pdf(DashboardService.Indicateurs indicateurs) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        Document document = new Document();
        try {
            PdfWriter.getInstance(document, sortie);
            document.open();
            document.add(new Paragraph("UniCampus — Tableau de bord"));
            for (var taux : indicateurs.tauxParModule()) {
                document.add(new Paragraph("Taux de réussite " + taux.moduleCode() + " : " + taux.taux() + " %"));
            }
            for (var salle : indicateurs.occupationSalles()) {
                document.add(new Paragraph("Séances salle " + salle.salleCode() + " : " + salle.seances()));
            }
            document.add(new Paragraph("Absences : " + indicateurs.absences()));
            document.add(new Paragraph("Absences justifiées : " + indicateurs.absencesJustifiees()));
            document.close();
        } catch (Exception e) {
            throw new IllegalStateException("Export PDF impossible", e);
        }
        return sortie.toByteArray();
    }

    private static String echapper(String valeur) {
        return valeur.replace(";", ",").replace("\n", " ");
    }
}
