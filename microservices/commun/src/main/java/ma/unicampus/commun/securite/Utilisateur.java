package ma.unicampus.commun.securite;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Utilisateur du jeton : rôles, étudiant lié et contrôle de propriété (S-07). */
public final class Utilisateur {

    private static final Logger LOG = LoggerFactory.getLogger(Utilisateur.class);

    private final JwtAuthenticationToken jeton;

    private Utilisateur(JwtAuthenticationToken jeton) {
        this.jeton = jeton;
    }

    public static Utilisateur de(JwtAuthenticationToken jeton) {
        return new Utilisateur(jeton);
    }

    public boolean aRole(String role) {
        return jeton.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    public String email() {
        return jeton.getToken().getClaimAsString("email");
    }

    /** Claim "etudiantId" ajouté au jeton par Keycloak ; absent pour le personnel. */
    public Long etudiantId() {
        Object valeur = jeton.getToken().getClaims().get("etudiantId");
        try {
            return valeur == null ? null : Long.valueOf(valeur.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Autorise l'étudiant lui-même ou un des rôles donnés ; sinon 403 journalisé. */
    public void exigerEtudiantOuRole(Long etudiantId, String... roles) {
        for (String role : roles) {
            if (aRole(role)) {
                return;
            }
        }
        if (aRole("ETUDIANT") && etudiantId != null && etudiantId.equals(etudiantId())) {
            return;
        }
        throw refuser("étudiant " + etudiantId);
    }

    public AccessDeniedException refuser(String ressource) {
        LOG.warn("Accès refusé : utilisateur={} ressource={}", jeton.getName(), ressource);
        return new AccessDeniedException("Accès refusé.");
    }
}
