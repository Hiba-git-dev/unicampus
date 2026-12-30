package ma.unicampus.core.api.dto;

public class EtudiantSearchCriteria {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private String nom;
    private String cne;
    private Long filiereId;
    private String promotion;
    private StatutEtudiant statut;
    private int page = DEFAULT_PAGE;
    private int size = DEFAULT_SIZE;

    public EtudiantSearchCriteria() {
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getCne() {
        return cne;
    }

    public void setCne(String cne) {
        this.cne = cne;
    }

    public Long getFiliereId() {
        return filiereId;
    }

    public void setFiliereId(Long filiereId) {
        this.filiereId = filiereId;
    }

    public String getPromotion() {
        return promotion;
    }

    public void setPromotion(String promotion) {
        this.promotion = promotion;
    }

    public StatutEtudiant getStatut() {
        return statut;
    }

    public void setStatut(StatutEtudiant statut) {
        this.statut = statut;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public enum StatutEtudiant {
        ACTIF,
        ARCHIVE,
        BOURSIER,
        NON_BOURSIER
    }
}
