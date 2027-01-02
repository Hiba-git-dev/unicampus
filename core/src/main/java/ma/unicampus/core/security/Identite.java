package ma.unicampus.core.security;

import jakarta.enterprise.context.RequestScoped;
import java.util.Set;

/** La seule source des identifiants métier est le jeton vérifié. */
@RequestScoped
public class Identite {
    public static final Set<String> ROLES = Set.of("ADMIN", "ENSEIGNANT", "ETUDIANT", "SCOLARITE",
            "RESPONSABLE_FILIERE", "BIBLIOTHECAIRE", "COMPTABLE", "SERVICE");

    private String nom;
    private Set<String> roles = Set.of();
    private Long etudiant;
    private Long enseignant;
    private Long filiere;

    void definir(String nom, Set<String> roles, Long etudiant, Long enseignant, Long filiere) {
        this.nom = nom;
        this.roles = Set.copyOf(roles);
        this.etudiant = etudiant;
        this.enseignant = enseignant;
        this.filiere = filiere;
    }

    public String nom() { return nom; }
    public boolean est(String role) { return roles.contains(role); }
    public Long etudiant() { return etudiant; }
    public Long enseignant() { return enseignant; }
    public Long filiere() { return filiere; }
}
