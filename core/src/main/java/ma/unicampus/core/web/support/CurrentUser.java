package ma.unicampus.core.web.support;

import jakarta.servlet.http.HttpServletRequest;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

/**
 * Lecture de l'utilisateur courant depuis la requête.
 *
 * <p>L'authentification elle-même (Keycloak / Jakarta Security) relève du bloc
 * E4. La couche web se contente de lire le principal et les rôles que le
 * conteneur a déjà validés, pour adapter le menu et les vues. Le contrôle
 * d'accès effectif reste côté serveur (S-06) : masquer un lien ne suffit pas.
 */
public final class CurrentUser {

    /** Rôles de la plateforme, section 4 du cahier des charges. */
    public static final List<String> ROLES = List.of(
            "ADMIN",
            "ENSEIGNANT",
            "RESPONSABLE_FILIERE",
            "SCOLARITE",
            "BIBLIOTHECAIRE",
            "COMPTABLE",
            "ETUDIANT");

    private CurrentUser() {
    }

    public static boolean isAuthenticated(HttpServletRequest request) {
        return request.getUserPrincipal() != null;
    }

    /** Nom de connexion, ou {@code null} si l'utilisateur n'est pas authentifié. */
    public static String username(HttpServletRequest request) {
        Principal principal = request.getUserPrincipal();
        return principal == null ? null : principal.getName();
    }

    /** Rôles effectivement détenus par l'utilisateur courant. */
    public static List<String> roles(HttpServletRequest request) {
        List<String> roles = new ArrayList<>();
        for (String role : ROLES) {
            if (request.isUserInRole(role)) {
                roles.add(role);
            }
        }
        return roles;
    }

    /** Une URL avec un identifiant ne peut pas remplacer le lien établi par Keycloak. */
    public static boolean ciblePermise(HttpServletRequest request) {
        if (!request.isUserInRole("ETUDIANT")) return true;
        Object id = request.getAttribute("monEtudiantId");
        return id instanceof Long && id.toString().equals(request.getParameter("etudiantId"));
    }

    public static boolean hasAnyRole(HttpServletRequest request, String... roles) {
        for (String role : roles) {
            if (request.isUserInRole(role)) {
                return true;
            }
        }
        return false;
    }
}
