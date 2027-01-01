package ma.unicampus.library.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Un titre du catalogue. Les copies physiques sont des {@link Exemplaire}. */
@Entity
@Table(name = "ouvrages")
public class Ouvrage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false, unique = true)
    private String isbn;

    @Column(nullable = false)
    private String titre;

    @Column(nullable = false)
    private String auteur;

    private String categorie;

    @Column(name = "annee_publication")
    private Integer anneePublication;

    protected Ouvrage() {
    }

    public Ouvrage(String isbn, String titre, String auteur, String categorie, Integer anneePublication) {
        modifier(isbn, titre, auteur, categorie, anneePublication);
    }

    public final void modifier(String isbn, String titre, String auteur, String categorie,
                               Integer anneePublication) {
        this.isbn = isbn;
        this.titre = titre;
        this.auteur = auteur;
        this.categorie = categorie;
        this.anneePublication = anneePublication;
    }

    public Long getId() {
        return id;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitre() {
        return titre;
    }

    public String getAuteur() {
        return auteur;
    }

    public String getCategorie() {
        return categorie;
    }

    public Integer getAnneePublication() {
        return anneePublication;
    }
}
