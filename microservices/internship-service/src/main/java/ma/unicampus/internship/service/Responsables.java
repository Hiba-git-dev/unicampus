package ma.unicampus.internship.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/**
 * Email du responsable de chaque filière, lu dans la configuration :
 * le cœur n'associe pas encore de responsable à une filière.
 */
@ConfigurationProperties("unicampus.stages")
public record Responsables(String responsableDefaut, Map<String, String> responsables) {

    public String email(String filiereCode) {
        return responsables == null ? responsableDefaut
                : responsables.getOrDefault(filiereCode, responsableDefaut);
    }
}
