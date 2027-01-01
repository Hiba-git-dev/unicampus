package ma.unicampus.ministere;

import jakarta.jws.WebService;

/**
 * Réponse prévisible pour la démonstration, selon le dernier chiffre du CNE :
 * 0 à 3 bourse totale, 4 à 6 partielle, sinon aucune.
 */
@WebService(serviceName = "BourseService", portName = "BoursePort",
        targetNamespace = "http://ministere.ma/bourses",
        endpointInterface = "ma.unicampus.ministere.BourseService")
public class BourseServiceImpl implements BourseService {

    @Override
    public StatutBourse consulterBourse(String cne, int annee) {
        if (cne == null || cne.isBlank()) {
            throw new IllegalArgumentException("CNE obligatoire.");
        }
        char dernier = cne.charAt(cne.length() - 1);
        if (dernier >= '0' && dernier <= '3') {
            return StatutBourse.TOTALE;
        }
        return dernier >= '4' && dernier <= '6' ? StatutBourse.PARTIELLE : StatutBourse.AUCUNE;
    }
}
