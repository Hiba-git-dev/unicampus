package ma.unicampus.core.security;

import jakarta.annotation.security.DeclareRoles;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.security.enterprise.AuthenticationStatus;
import jakarta.security.enterprise.authentication.mechanism.http.HttpAuthenticationMechanism;
import jakarta.security.enterprise.authentication.mechanism.http.HttpMessageContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jose4j.jwa.AlgorithmConstraints;
import org.jose4j.jwk.HttpsJwks;
import org.jose4j.jws.AlgorithmIdentifiers;
import org.jose4j.jwt.JwtClaims;
import org.jose4j.jwt.MalformedClaimException;
import org.jose4j.jwt.consumer.InvalidJwtException;
import org.jose4j.jwt.consumer.JwtConsumer;
import org.jose4j.jwt.consumer.JwtConsumerBuilder;
import org.jose4j.keys.resolvers.HttpsJwksVerificationKeyResolver;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Jakarta Security. Même validation pour le relais OIDC et les clients machine. */
@ApplicationScoped
@DeclareRoles({"ADMIN", "ENSEIGNANT", "ETUDIANT", "SCOLARITE", "RESPONSABLE_FILIERE",
        "BIBLIOTHECAIRE", "COMPTABLE", "SERVICE"})
public class Authentification implements HttpAuthenticationMechanism {
    @Inject Identite identite;

    private final JwtConsumer jetons = new JwtConsumerBuilder()
            .setRequireExpirationTime().setRequireSubject()
            .setExpectedIssuer("http://localhost:8180/realms/unicampus")
            .setExpectedAudience("unicampus-api")
            .setJwsAlgorithmConstraints(AlgorithmConstraints.ConstraintType.PERMIT,
                    AlgorithmIdentifiers.RSA_USING_SHA256)
            .setVerificationKeyResolver(new HttpsJwksVerificationKeyResolver(new HttpsJwks(
                    "http://keycloak:8080/realms/unicampus/protocol/openid-connect/certs")))
            .build();

    @Override
    public AuthenticationStatus validateRequest(HttpServletRequest req, HttpServletResponse res,
                                                HttpMessageContext ctx) {
        // Réservé au réseau Docker, sans route publique sur le Gateway.
        if ("/interne/metrics".equals(req.getServletPath())) return ctx.doNothing();
        String header = req.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) return ctx.responseUnauthorized();
        try {
            JwtClaims claims = jetons.processToClaims(header.substring(7));
            Set<String> roles = roles(claims.getClaimValue("realm_access"));
            boolean machine = "unicampus-services".equals(claims.getStringClaimValue("azp"));
            if (roles.size() != 1 || machine != roles.contains("SERVICE")) return interdit(res);
            String nom = machine ? "unicampus-services" : claims.getStringClaimValue("email");
            if (nom == null || nom.isBlank()) return interdit(res);
            identite.definir(nom, roles, id(claims, "etudiantId"), id(claims, "enseignantId"),
                    id(claims, "filiereId"));
            if ((roles.contains("ETUDIANT") && identite.etudiant() == null)
                    || (roles.contains("ENSEIGNANT") && identite.enseignant() == null)
                    || (roles.contains("RESPONSABLE_FILIERE") && identite.filiere() == null)) return interdit(res);
            return ctx.notifyContainerAboutLogin(nom, roles);
        } catch (InvalidJwtException | MalformedClaimException | NumberFormatException ex) {
            return ctx.responseUnauthorized();
        }
    }

    private AuthenticationStatus interdit(HttpServletResponse res) {
        res.setStatus(403);
        return AuthenticationStatus.SEND_FAILURE;
    }

    static Set<String> roles(Object realm) {
        Set<String> result = new HashSet<>();
        if (realm instanceof Map<?, ?> map && map.get("roles") instanceof List<?> liste) {
            for (Object r : liste) if (r instanceof String s && Identite.ROLES.contains(s)) result.add(s);
        }
        return result;
    }

    private Long id(JwtClaims claims, String key) {
        Object value = claims.getClaimValue(key);
        return value == null ? null : Long.valueOf(value.toString());
    }
}
