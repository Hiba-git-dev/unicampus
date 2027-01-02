package ma.unicampus.notification.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Traduit un événement métier en texte lisible. Ajouter un "case" suffit pour un nouveau type. */
@Component
public class Redacteur {

    public record Texte(String titre, String message, String lien) {
    }

    public Optional<Texte> rediger(String type, JsonNode e) {
        return Optional.ofNullable(switch (type) {
            // Événements du cœur (contrat de core/INTEGRATION_E1.md)
            case "INSCRIPTION_VALIDEE" -> new Texte("Inscription validée",
                    "Votre inscription au module n°" + lire(e, "moduleId") + " est validée.", "/inscriptions");
            case "PLACE_PROPOSEE" -> new Texte("Une place s'est libérée",
                    "Une place vous est proposée dans le module n°" + lire(e, "moduleId")
                            + ". Acceptez-la avant le " + lire(e, "expiration") + ".", "/inscriptions");
            // La moyenne n'est pas envoyée par email : elle se consulte après connexion.
            case "NOTES_PUBLIEES" -> new Texte("Notes publiées",
                    "Vos notes du semestre sont disponibles.", "/examens");
            case "PREREQUIS_FORCE" -> new Texte("Prérequis forcé",
                    "Une inscription a été forcée sur le module n°" + lire(e, "moduleId")
                            + " (motif : " + lire(e, "justification") + ").", "/inscriptions");
            case "EXAMEN_PLANIFIE" -> new Texte("Examen planifié",
                    "Un examen (" + lire(e, "session") + ") du module n°" + lire(e, "moduleId")
                            + " est prévu le " + lire(e, "dateDebut") + ".", "/examens");
            case "RAPPEL_INSCRIPTION" -> new Texte("Échéance d'inscription",
                    "Les inscriptions du semestre " + lire(e, "code")
                            + " se terminent le " + lire(e, "echeance") + ".", "/inscriptions");

            case "RETARD_PRET" -> new Texte("Livre en retard",
                    "« " + lire(e, "titre") + " » a " + lire(e, "joursRetard") + " jour(s) de retard."
                            + (e.path("suspendu").asBoolean()
                            ? " Votre droit d'emprunt est suspendu, pénalité actuelle : "
                              + lire(e, "penalite") + " MAD." : ""), null);
            case "RESERVATION_PRETE" -> new Texte("Réservation disponible",
                    "« " + lire(e, "titre") + " » vous attend jusqu'au " + lire(e, "expireLe") + ".", null);

            case "FACTURE_EMISE" -> new Texte("Nouvelle facture",
                    "Facture " + lire(e, "numero") + " : " + lire(e, "montant") + " MAD à payer.", null);
            case "PAIEMENT_RECU" -> new Texte("Paiement reçu",
                    "Nous avons reçu " + lire(e, "montant") + " MAD. Reste à payer : " + lire(e, "reste") + " MAD.",
                    null);
            case "ECHEANCE_IMPAYEE" -> new Texte("Échéance impayée",
                    "Une échéance de " + lire(e, "montant") + " MAD était due le " + lire(e, "dateEcheance") + ".",
                    null);

            case "STAGE_STATUT" -> new Texte("Convention de stage",
                    "Votre convention chez " + lire(e, "entreprise") + " est passée au statut "
                            + lire(e, "statut") + ".", null);
            case "STAGE_A_RISQUE" -> new Texte("Stage à risque",
                    "Le stage de l'étudiant n°" + lire(e, "stagiaireId") + " chez " + lire(e, "entreprise")
                            + " demande votre attention : " + lire(e, "motif") + ".", null);
            default -> null;
        });
    }

    private static String lire(JsonNode e, String champ) {
        return e.path(champ).asText("?");
    }
}
