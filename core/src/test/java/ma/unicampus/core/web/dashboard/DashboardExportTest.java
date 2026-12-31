package ma.unicampus.core.web.dashboard;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardExportTest {

    private DashboardService.Indicateurs indicateurs() {
        return new DashboardService.Indicateurs(
                List.of(new DashboardService.TauxModule("JAVA", 10, 8, 80.0)),
                List.of(new DashboardService.OccupationSalle("A1", 5)),
                12, 3);
    }

    @Test
    void tauxCalcule() {
        assertEquals(80.0, DashboardService.taux(8, 10));
        assertEquals(0.0, DashboardService.taux(0, 0));
    }

    @Test
    void exportCsv() {
        String csv = new String(DashboardExport.csv(indicateurs()), StandardCharsets.UTF_8);
        assertTrue(csv.contains("JAVA;80.0%"));
        assertTrue(csv.contains("Absences;12"));
    }

    @Test
    void exportPdf() {
        byte[] pdf = DashboardExport.pdf(indicateurs());
        assertTrue(new String(pdf, 0, 4, StandardCharsets.UTF_8).startsWith("%PDF"));
    }
}
