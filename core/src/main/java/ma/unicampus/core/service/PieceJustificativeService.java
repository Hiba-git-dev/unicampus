package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.interceptor.Interceptors;
import ma.unicampus.core.security.Audit;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.PieceJustificativeResponse;
import ma.unicampus.core.domain.DossierAcademique;
import ma.unicampus.core.domain.PieceJustificative;
import ma.unicampus.core.domain.TypePieceJustificative;

import com.lowagie.text.pdf.PdfReader;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Stateless
@RolesAllowed({"SCOLARITE", "ETUDIANT"})
@Interceptors(Audit.class)
public class PieceJustificativeService {

    public static final long TAILLE_MAX_OCTETS = 10L * 1024L * 1024L;
    private static final byte[] MAGIC_PDF = {0x25, 0x50, 0x44, 0x46, 0x2D};
    private static final byte[] MAGIC_JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] MAGIC_PNG = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    private Path repertoireBase = resoudreRepertoireBase();

    void setRepertoireBase(Path repertoireBase) {
        this.repertoireBase = repertoireBase;
    }

    public PieceJustificativeResponse deposer(Long etudiantId,
                                              TypePieceJustificative type,
                                              String nomOriginal,
                                              byte[] contenu) {
        if (type == null) {
            throw new MetierException(MetierException.ErrorCode.BAD_REQUEST, "Le type de pièce est obligatoire.");
        }
        if (contenu == null || contenu.length == 0) {
            throw new MetierException(MetierException.ErrorCode.BAD_REQUEST, "Le fichier transmis est vide.");
        }
        if (contenu.length > TAILLE_MAX_OCTETS) {
            throw new MetierException(
                    MetierException.ErrorCode.PAYLOAD_TOO_LARGE,
                    "La taille du fichier dépasse la limite autorisée de 10 Mo."
            );
        }

        TypeDetecte detecte = detecterTypeMime(contenu);
        verifierStructure(contenu, detecte);
        DossierAcademique dossier = exigerDossier(etudiantId);

        String nomNettoye = nettoyerNomOriginal(nomOriginal, detecte.extension());
        String nomStocke = UUID.randomUUID() + detecte.extension();
        String cheminRelatif = etudiantId + "/" + nomStocke;
        Path destination = resoudreCheminSecurise(cheminRelatif);

        try {
            Files.createDirectories(destination.getParent());
            Files.write(destination, contenu);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d’enregistrer la pièce justificative sur le disque.", e);
        }

        PieceJustificative piece = new PieceJustificative(
                dossier,
                type,
                nomNettoye,
                nomStocke,
                detecte.mime(),
                contenu.length,
                cheminRelatif
        );
        entityManager.persist(piece);
        dossier.getPieces().add(piece);
        entityManager.flush();
        return versResponse(piece);
    }

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
    public List<PieceJustificativeResponse> lister(Long etudiantId) {
        DossierAcademique dossier = exigerDossier(etudiantId);
        return entityManager.createNamedQuery(PieceJustificative.FIND_BY_DOSSIER_ID, PieceJustificative.class)
                .setParameter("dossierId", dossier.getId())
                .getResultList()
                .stream()
                .map(PieceJustificativeService::versResponse)
                .toList();
    }

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
    public ContenuPiece telecharger(Long etudiantId, Long pieceId) {
        PieceJustificative piece = exigerPiece(etudiantId, pieceId);
        Path fichier = resoudreCheminSecurise(piece.getCheminRelatif());
        if (!Files.exists(fichier)) {
            throw new MetierException(
                    MetierException.ErrorCode.NOT_FOUND,
                    "Le fichier de la pièce justificative est introuvable sur le stockage."
            );
        }
        try {
            return new ContenuPiece(piece.getNomOriginal(), piece.getTypeMime(), Files.readAllBytes(fichier));
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire la pièce justificative.", e);
        }
    }

    public void supprimer(Long etudiantId, Long pieceId) {
        DossierAcademique dossier = exigerDossier(etudiantId);
        PieceJustificative piece = exigerPiece(etudiantId, pieceId);
        Path fichier = resoudreCheminSecurise(piece.getCheminRelatif());

        dossier.getPieces().remove(piece);
        entityManager.remove(piece);
        entityManager.flush();

        try {
            Files.deleteIfExists(fichier);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de supprimer le fichier de la pièce justificative.", e);
        }
    }

    public TypeDetecte detecterTypeMime(byte[] contenu) {
        if (commencePar(contenu, MAGIC_PDF)) {
            return new TypeDetecte("application/pdf", ".pdf");
        }
        if (commencePar(contenu, MAGIC_JPEG)) {
            return new TypeDetecte("image/jpeg", ".jpg");
        }
        if (commencePar(contenu, MAGIC_PNG)) {
            return new TypeDetecte("image/png", ".png");
        }
        throw new MetierException(
                MetierException.ErrorCode.UNSUPPORTED_MEDIA_TYPE,
                "Format de fichier non autorisé. Seuls PDF, JPG et PNG sont acceptés."
        );
    }

    // S-15. Un préfixe valide ne suffit pas à faire un document lisible.
    private static void verifierStructure(byte[] contenu, TypeDetecte type) {
        try {
            if ("application/pdf".equals(type.mime())) {
                try (PdfReader pdf = new PdfReader(contenu)) {
                    if (pdf.getNumberOfPages() > 0 && pdf.getPageN(1) != null) return;
                }
            } else {
                try (var flux = new MemoryCacheImageInputStream(new ByteArrayInputStream(contenu))) {
                    var lecteurs = ImageIO.getImageReadersByMIMEType(type.mime());
                    if (lecteurs.hasNext()) {
                        var lecteur = lecteurs.next();
                        try {
                            lecteur.setInput(flux, true, true);
                            // Échantillonner les grandes photos pour limiter la mémoire du décodage.
                            int dimension = Math.max(lecteur.getWidth(0), lecteur.getHeight(0));
                            int pas = Math.max(1, Math.ceilDiv(dimension, 1024));
                            var options = lecteur.getDefaultReadParam();
                            options.setSourceSubsampling(pas, pas, 0, 0);
                            if (lecteur.read(0, options) != null) return;
                        } finally {
                            lecteur.dispose();
                        }
                    }
                }
            }
        } catch (IOException | RuntimeException invalide) {
            // Ne pas transmettre le détail du parseur ou du fichier au client.
        }
        throw new MetierException(MetierException.ErrorCode.UNSUPPORTED_MEDIA_TYPE,
                "Pièce invalide ou illisible.");
    }

    static PieceJustificativeResponse versResponse(PieceJustificative piece) {
        PieceJustificativeResponse response = new PieceJustificativeResponse();
        response.setId(piece.getId());
        response.setDossierId(piece.getDossier().getId());
        response.setType(piece.getType());
        response.setNomOriginal(piece.getNomOriginal());
        response.setNomStocke(piece.getNomStocke());
        response.setTypeMime(piece.getTypeMime());
        response.setTailleOctets(piece.getTailleOctets());
        response.setDateDepot(piece.getDateDepot());
        return response;
    }

    private DossierAcademique exigerDossier(Long etudiantId) {
        List<DossierAcademique> resultats = entityManager
                .createNamedQuery(DossierAcademique.FIND_BY_ETUDIANT_ID, DossierAcademique.class)
                .setParameter("etudiantId", etudiantId)
                .getResultList();
        if (resultats.isEmpty()) {
            throw new MetierException(
                    MetierException.ErrorCode.NOT_FOUND,
                    "Le dossier académique de cet étudiant n’existe pas."
            );
        }
        return resultats.get(0);
    }

    private PieceJustificative exigerPiece(Long etudiantId, Long pieceId) {
        DossierAcademique dossier = exigerDossier(etudiantId);
        PieceJustificative piece = entityManager.find(PieceJustificative.class, pieceId);
        if (piece == null || !piece.getDossier().getId().equals(dossier.getId())) {
            throw new MetierException(
                    MetierException.ErrorCode.NOT_FOUND,
                    "La pièce justificative demandée n’existe pas."
            );
        }
        return piece;
    }

    private Path resoudreCheminSecurise(String cheminRelatif) {
        Path base = repertoireBase.toAbsolutePath().normalize();
        Path cible = base.resolve(cheminRelatif).normalize();
        if (!cible.startsWith(base)) {
            throw new MetierException(MetierException.ErrorCode.BAD_REQUEST, "Chemin de stockage invalide.");
        }
        return cible;
    }

    private String nettoyerNomOriginal(String nomOriginal, String extension) {
        if (nomOriginal == null || nomOriginal.isBlank()) {
            return "piece" + extension;
        }
        String baseName = nomOriginal.replace('\\', '/');
        int lastSlash = baseName.lastIndexOf('/');
        if (lastSlash >= 0) {
            baseName = baseName.substring(lastSlash + 1);
        }
        baseName = baseName.replaceAll("[\\r\\n\\t\"<>|:*?]", "_").trim();
        if (baseName.isEmpty()) {
            return "piece" + extension;
        }
        return baseName.length() > 255 ? baseName.substring(0, 255) : baseName;
    }

    private boolean commencePar(byte[] contenu, byte[] signature) {
        if (contenu.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (contenu[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }

    private static Path resoudreRepertoireBase() {
        String configured = System.getProperty("unicampus.upload.dir");
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("UNICAMPUS_UPLOAD_DIR");
        }
        if (configured == null || configured.isBlank()) {
            configured = Paths.get(System.getProperty("java.io.tmpdir"), "unicampus-uploads").toString();
        }
        return Paths.get(configured);
    }

    public record TypeDetecte(String mime, String extension) {
    }

    public record ContenuPiece(String nomOriginal, String typeMime, byte[] contenu) {
    }
}
