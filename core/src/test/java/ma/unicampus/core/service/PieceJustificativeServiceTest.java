package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.PieceJustificativeResponse;
import ma.unicampus.core.domain.DossierAcademique;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.PieceJustificative;
import ma.unicampus.core.domain.TypePieceJustificative;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PieceJustificativeServiceTest {

    private static final byte[] SAMPLE_PDF = exemplePdf();

    private static byte[] exemplePdf() {
        var sortie = new java.io.ByteArrayOutputStream();
        try (var doc = new com.lowagie.text.Document()) {
            com.lowagie.text.pdf.PdfWriter.getInstance(doc, sortie);
            doc.open();
            doc.add(new com.lowagie.text.Paragraph("Pièce de démonstration"));
        }
        return sortie.toByteArray();
    }
    private static final byte[] SAMPLE_JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
    private static final byte[] SAMPLE_PNG = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00
    };

    @TempDir
    Path tempDir;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<DossierAcademique> dossierQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<PieceJustificative> pieceQuery;

    @InjectMocks
    private PieceJustificativeService service;

    private DossierAcademique dossier;

    @BeforeEach
    void setup() throws Exception {
        service.setRepertoireBase(tempDir);
        Filiere filiere = new Filiere("INFO", "Informatique");
        Etudiant etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "0600000000", "CNE123", filiere, false);
        dossier = new DossierAcademique(etudiant, "INFO", "2026", 60);
        setId(dossier, 100L);
    }

    @Test
    void deposerPdfEnregistreHorsBaseAvecNomAleatoireEtTelechargePuisSupprime() throws Exception {
        mockDossier();

        PieceJustificativeResponse res = service.deposer(
                5L, TypePieceJustificative.CNI, "../../malveillant/cni.pdf", SAMPLE_PDF);

        assertEquals("application/pdf", res.getTypeMime());
        assertEquals("cni.pdf", res.getNomOriginal());
        assertTrue(res.getNomStocke().endsWith(".pdf"));
        assertFalse(res.getNomStocke().contains("malveillant"));
        assertTrue(Files.exists(tempDir.resolve("5").resolve(res.getNomStocke())));

        PieceJustificative entity = dossier.getPieces().get(0);
        setId(entity, 55L);
        when(entityManager.find(PieceJustificative.class, 55L)).thenReturn(entity);

        PieceJustificativeService.ContenuPiece telecharge = service.telecharger(5L, 55L);
        assertEquals("application/pdf", telecharge.typeMime());
        assertArrayEquals(SAMPLE_PDF, telecharge.contenu());

        service.supprimer(5L, 55L);
        assertFalse(Files.exists(tempDir.resolve("5").resolve(res.getNomStocke())));
    }

    @Test
    void detecteJpgEtPngParMagicBytes() {
        assertEquals("image/jpeg", service.detecterTypeMime(SAMPLE_JPG).mime());
        assertEquals("image/png", service.detecterTypeMime(SAMPLE_PNG).mime());
    }

    @Test
    void refuseLesSignaturesSansDocument() {
        for (byte[] tronque : List.of(SAMPLE_JPG, SAMPLE_PNG, "%PDF-1.7 contenu".getBytes())) {
            var erreur = assertThrows(MetierException.class, () ->
                    service.deposer(5L, TypePieceJustificative.CNI, "exemple.pdf", tronque));
            assertEquals(MetierException.ErrorCode.UNSUPPORTED_MEDIA_TYPE, erreur.getErrorCode());
        }
        assertTrue(dossier.getPieces().isEmpty());
    }

    @Test
    void accepteLesDeuxImagesSansSeFierALextension() throws Exception {
        mockDossier();
        var image = new java.awt.image.BufferedImage(8, 8, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (String format : List.of("jpeg", "png")) {
            var sortie = new java.io.ByteArrayOutputStream();
            assertTrue(javax.imageio.ImageIO.write(image, format, sortie));
            var piece = service.deposer(5L, TypePieceJustificative.CNI, "image.pdf", sortie.toByteArray());
            assertEquals("image/" + format, piece.getTypeMime());
        }
    }

    @Test
    void refuseUnFichierFalsifieEtTropGrosEtVide() {
        MetierException spoof = assertThrows(MetierException.class,
                () -> service.deposer(5L, TypePieceJustificative.CNI, "faux.pdf", "<script>alert(1)</script>".getBytes()));
        assertEquals(MetierException.ErrorCode.UNSUPPORTED_MEDIA_TYPE, spoof.getErrorCode());

        MetierException vide = assertThrows(MetierException.class,
                () -> service.deposer(5L, TypePieceJustificative.CNI, "vide.pdf", new byte[0]));
        assertEquals(MetierException.ErrorCode.BAD_REQUEST, vide.getErrorCode());

        byte[] tropGrand = new byte[(int) PieceJustificativeService.TAILLE_MAX_OCTETS + 1];
        MetierException max = assertThrows(MetierException.class,
                () -> service.deposer(5L, TypePieceJustificative.CNI, "gros.pdf", tropGrand));
        assertEquals(MetierException.ErrorCode.PAYLOAD_TOO_LARGE, max.getErrorCode());

        MetierException sansType = assertThrows(MetierException.class,
                () -> service.deposer(5L, null, "doc.pdf", SAMPLE_PDF));
        assertEquals(MetierException.ErrorCode.BAD_REQUEST, sansType.getErrorCode());
    }

    @Test
    void listerPiecesDuDossier() {
        mockDossier();
        when(entityManager.createNamedQuery(PieceJustificative.FIND_BY_DOSSIER_ID, PieceJustificative.class))
                .thenReturn(pieceQuery);
        when(pieceQuery.setParameter("dossierId", 100L)).thenReturn(pieceQuery);
        when(pieceQuery.getResultList()).thenReturn(List.of());

        assertEquals(0, service.lister(5L).size());
    }

    private void mockDossier() {
        when(entityManager.createNamedQuery(DossierAcademique.FIND_BY_ETUDIANT_ID, DossierAcademique.class))
                .thenReturn(dossierQuery);
        when(dossierQuery.setParameter("etudiantId", 5L)).thenReturn(dossierQuery);
        when(dossierQuery.getResultList()).thenReturn(List.of(dossier));
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field f = entity.getClass().getDeclaredField("id");
        f.setAccessible(true);
        f.set(entity, id);
    }
}
