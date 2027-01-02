# Microservices et intégration - Bloc E3 (Zakaria)

Périmètre : F-15 à F-27, RM-03 à RM-05. Spring Boot 3.5, Java 21.

> **Intégration E4.** Dans le Compose de la racine, les ports métier ci-dessous sont internes. Passer par [le Gateway HTTPS](../README.md#architecture-et-accès) avec un jeton Bearer et le préfixe du service. Les exemples directs et la documentation sur localhost concernent un lancement individuel. Conserver le fichier `.env` si le projet est déjà initialisé.

| Service | Port | Rôle | Base |
|---|---|---|---|
| discovery-service | 8761 | Annuaire Eureka | - |
| config-service | 8888 (interne) | Configuration partagée | - |
| library-service | 8081 | Catalogue, prêts, réservations, pénalités | PostgreSQL `library` |
| internship-service | 8082 | Conventions de stage | PostgreSQL `internship` |
| tuition-service | 8083 | Factures, bourses, paiements | PostgreSQL `tuition` |
| notification-service | 8084 | Email, SMS simulé, temps réel, historique | MongoDB `notification` |
| ministere-service | 8090 (interne) | Simulateur SOAP des bourses | - |

`commun` contient le code partagé (sécurité, erreurs, événements), `commun-test` la base des tests.
MailHog affiche les emails sur http://localhost:8025. La documentation interactive OpenAPI utilise Scalar à l’adresse historique `http://localhost:<port>/swagger-ui.html`. La description JSON reste sous `/v3/api-docs`. Les services chargent le JavaScript embarqué localement.

## Lancer et tester

```bash
test -f .env || python3 deploy/init-env.py     # à la racine
docker compose up -d --build
cd microservices && mvn verify            # Docker doit être démarré (Testcontainers)
```

## Comment ça circule

```mermaid
flowchart LR
    Coeur -- événements --> Topic((UniCampusEvents))
    Library[library] --> Topic
    Internship[internship] --> Topic
    Tuition[tuition] --> Topic
    Topic -- ETUDIANT_INSCRIT --> Tuition
    Topic --> Notif[notification]
    Etudiant -- POST /conventions --> File[(stage.demandes)] --> Internship
    Tuition -- SOAP --> Ministere
    Notif --> Email
    Notif --> Direct[(notifications.temps-reel)] --> Coeur
```

- **Aucun événement perdu** : il est écrit dans la table `evenements_sortants` avec la donnée métier, puis
  envoyé. Si Artemis est arrêté, il part à son retour. Il peut arriver deux fois : `eventId` évite le doublon.
- **DLQ** : après 10 échecs, le broker déplace le message dans la file `DLQ`.

### RM-03 : Ministère indisponible

```mermaid
sequenceDiagram
    Comptable->>tuition: POST /factures (boursier)
    tuition->>tuition: facture EN_ATTENTE_MINISTERE
    tuition->>Ministere: consulterBourse (3 essais, disjoncteur)
    alt réponse
        Ministere-->>tuition: TOTALE, PARTIELLE ou AUCUNE
        tuition->>tuition: réduction plafonnée, EMISE, échéancier
    else panne
        tuition-->>Comptable: 201, EN_ATTENTE_MINISTERE
        loop chaque minute
            tuition->>Ministere: nouvel essai
        end
    end
```

## Choix à faire valider par l'enseignant

- **Barème RM-03 provisoire** : tarifs, pourcentages et plafond dans `tuition-service/src/main/resources/application.yml`.
- **RM-04** : dès que 7 jours sont dépassés, tous les jours de retard comptent (10 jours = 50 MAD).
  « Dans l'année » = année civile de l'échéance. La suspension dure jusqu'à la régularisation.
- **RM-05** : chaque note compte séparément ; une seule sous 8/20 déclenche l'alerte.
- **Entreprise sans compte** : la scolarité enregistre sa signature, l'encadrant saisit sa note.

## Ce que chaque bloc doit brancher

### E4 - Soulafa (Keycloak, Gateway, cœur dans Docker)
- Realm `unicampus`, avec les 7 rôles du cahier en rôles de realm, plus le rôle technique `SERVICE`.
- URL publique du realm fixée à `http://localhost:8180`, sinon l'émetteur des jetons est refusé.
- Chaque jeton contient l'audience `unicampus-api` et `email` ; celui d'un étudiant contient aussi
  `etudiantId`, l'identifiant de l'étudiant dans le cœur.
- Client confidentiel `unicampus-services` (client_credentials, rôle `SERVICE`), secret dans `SERVICE_CLIENT_SECRET`.
- Cœur joignable sur `http://core:8080/core` ; topic WildFly relié à l'adresse Artemis `UniCampusEvents`.
- Gateway : services trouvés dans Eureka (`lb://library-service`...), en-tête `X-Correlation-Id` à propager.
- Prometheus : `/actuator/prometheus` sur chaque service.

### E1 - Hiba (cœur)
- Publier `ETUDIANT_INSCRIT` à l'inscription administrative, pour générer la facture (F-22) :
  `{"etudiantId":1,"cne":"...","filiereCode":"GI","etablissementCode":"ENSAM","boursier":true,"annee":2026}`
- `GET /api/v1/etudiants/{id}` doit accepter le rôle `SERVICE`.
- `EXAMEN_PLANIFIE`, `RAPPEL_INSCRIPTION` et `PREREQUIS_FORCE` ne désignent aucun email : ils sont ignorés
  par notification-service. Ajouter un champ `destinataire` (email) par personne à prévenir, puis un texte
  dans `Redacteur.java`.
- `Filiere` n'a pas de responsable : en attendant, les emails sont dans la configuration d'internship-service.

### E2 - Fadoua (écrans)
- **Temps réel** : lire la file JMS `notifications.temps-reel` avec un MDB, puis appeler
  `NotificationsEndpoint.publier(destinataire, type, titre, message, lien)`. Message :
  `{"id","destinataire","type","titre","message","lien","date","lue"}`. `destinataire` est un email : il doit
  être égal au nom de connexion Keycloak.
- **Lu / non lu** : `PUT /api/v1/notifications/{id}/lue`.
- **Dashboard** : `GET /api/v1/statistiques/recouvrement` (8083) et
  `GET /api/v1/statistiques/ouvrages-plus-empruntes` (8081), avec le rôle `SERVICE`.

## Limites connues
- Essai complet fait avec un vrai Keycloak, mais un cœur simulé : il n'est pas encore dans Docker.
- Le compte PostgreSQL est commun aux services, même si chaque service a sa base.
- Le code d'établissement ou de filière n'est pas vérifié auprès du cœur.
- Aucune page web pour la bibliothèque, les stages et les frais : tout passe par l'API.
- Aucun jeu de données de démonstration (D-11).

## Documentation d'API
`docs/openapi/` (OpenAPI), `docs/ministere-bourses.wsdl` (WSDL), `docs/UniCampus-E3.postman_collection.json` (Postman).

Bloc développé avec l'aide de Claude Code, à déclarer dans le rapport (section 12.1 du cahier).
