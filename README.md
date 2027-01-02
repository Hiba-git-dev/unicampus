# UniCampus

[![CI](https://github.com/Hiba-git-dev/unicampus/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/Hiba-git-dev/unicampus/actions/workflows/ci.yml)

UniCampus réunit la scolarité, les cours et les services étudiants dans un cœur Jakarta EE 10 et des microservices Spring Boot. Java 21 et Maven sont nécessaires pour compiler hors conteneur. La pile de démonstration utilise Docker Compose et des conteneurs Linux.

## Démarrage local

Sur une copie neuve, la procédure du cahier est la suivante.

```powershell
Copy-Item .env.example .env
docker compose up -d
docker compose ps
```

Les valeurs `changez-moi-*` sont publiques et réservées à une démonstration isolée. Pour créer directement un fichier avec des valeurs aléatoires, utiliser **à la place de la copie** `python deploy/init-env.py` avant le premier démarrage. Ce script refuse d'écraser un fichier existant. Garder le fichier local et ne jamais communiquer les mots de passe ni la sortie complète de `docker compose config`.

PostgreSQL crée les comptes et le schéma d'audit sur un volume vide. Keycloak importe le realm uniquement s'il est absent. Sur une installation plus ancienne, changer le nom du projet Compose avec `docker compose -p campus-e4 up -d` pour tester avec de nouveaux volumes, après avoir libéré les ports. Ne pas supprimer les données de l'équipe. Sur un volume déjà initialisé, modifier `.env` ne migre ni les rôles PostgreSQL ni les secrets Keycloak.

Le broker de la démo cible Artemis 2.58.0. Pour évaluer la mise à jour depuis l’ancienne image 2.37, garder le volume original intact et lancer un projet Compose distinct. Tester les événements JMS avant toute migration des données du groupe.

Ouvrir [le portail](https://localhost:8443/core/). Le certificat de développement est auto-signé. La redirection va vers le realm local `unicampus`. Utiliser le nom complet du compte et la valeur locale de `DEMO_PASSWORD`. Ne pas réutiliser ce mot de passe ailleurs.

| Rôle | Compte de démonstration | Premier essai |
|---|---|---|
| ADMIN | `admin@unicampus.test` | Administration, filières, audit, lien vers la console de gestion |
| ENSEIGNANT | `prof1@unicampus.test`, `prof2@unicampus.test` | Module 1, titulaire 501, collègue 502 |
| RESPONSABLE_FILIERE | `responsable@unicampus.test` | Filière 1, délibérations |
| SCOLARITE | `scolarite@unicampus.test` | Dossiers, inscriptions, attestations |
| BIBLIOTHECAIRE | `bibliothecaire@unicampus.test` | Catalogue et prêts de la bibliothèque |
| COMPTABLE | `comptable@unicampus.test` | Factures et paiements |
| ETUDIANT | `etudiant1@unicampus.test`, `etudiant2@unicampus.test` | Comparer le dossier 1 avec le compte 2 |

Le premier peuplement du cœur crée 4 établissements, 30 enseignants et 500 étudiants. Seuls les comptes de démonstration listés sont importés dans Keycloak. Le compte technique `unicampus-services` utilise le flux `client_credentials`. Le compte d'administration initial de Keycloak est distinct du compte ADMIN du campus.

## Architecture et accès

```mermaid
flowchart LR
  U[Navigateur ou API] -->|HTTPS 8443| G[Spring Cloud Gateway]
  U -->|OIDC 8180 local| K[Keycloak]
  G -->|JWT| W[WildFly /core]
  G --> E[Eureka]
  G -->|JWT et découverte| S[Services E3]
  S --> C[Config Server]
  S -->|SOAP| M[Ministère]
  S -->|client_credentials| W
  W --> A[Artemis]
  A <--> S
  W --> P[(PostgreSQL core)]
  S --> B[(PostgreSQL par domaine et MongoDB)]
  R[Prometheus] --> G
  R --> W
  R --> S
  F[Grafana] --> R
```

| Cible | Accès |
|---|---|
| Portail et API du cœur | `https://localhost:8443/core/` et `/core/api/v1/` |
| Bibliothèque, stages, frais, notifications | Préfixes `/library`, `/internship`, `/tuition`, `/notification` suivis de `/api/v1/...` sur le Gateway |
| Identité et console du realm | [Keycloak](http://localhost:8180/admin/unicampus/console/) |
| Supervision | [Prometheus](http://localhost:9090/targets), [Grafana](http://localhost:3000/d/unicampus) avec `admin` et `GRAFANA_PASSWORD` |
| Outils de démonstration | [Artemis](http://localhost:8161/console/), [MailHog](http://localhost:8025) |
| Réseau interne | `core:8080/core`, `discovery-service:8761`, `config-service:8888`, `ministere-service:8090`, services métier 8081–8084 |

Les API exigent un jeton Bearer même avec une session du portail. Le serveur d'identité HTTP sur la boucle locale est une contrainte d'intégration de la démo E3. Avant exposition extérieure, prévoir une URL HTTPS d'identité, des certificats de confiance, un realm sans comptes de démonstration et la désactivation du client de test.

## Répartition et validation

| Bloc | Responsable | Contrat |
|---|---|---|
| E1 | Hiba | [JPA, EJB et règles scolaires](core/INTEGRATION_E1.md) |
| E2 | Fadoua | [Servlets, JSP, WebSocket et tableau de bord](core/INTEGRATION_E2.md) |
| E3 | Zakaria | [Microservices, découverte, JMS, SOAP et API](microservices/README.md) |
| E4 | Soulafa | [Identité, sécurité, audit et DevOps](docs/E4-VERIFICATION.md) |

Le §10 classe le Gateway en E3. Dans cette équipe, Soulafa assure son intégration de sécurité et de déploiement dans `microservices/gateway` conformément à #42. Les routes et les contrats de service restent à coordonner avec Zakaria.

```powershell
docker pull postgres:16
docker pull mongo:7
mvn -B -ntp -f core/pom.xml clean verify
mvn -B -ntp -f microservices/pom.xml clean verify
python deploy/check-tests.py core
python deploy/check-tests.py microservices
docker compose config --quiet
python deploy/compose-prod.py --check
```

Démarrer Docker avant les tests. Le préchargement évite de consommer la fenêtre de démarrage de Testcontainers lors du premier téléchargement. Le [bilan E4](docs/E4-VERIFICATION.md) distingue les tests locaux, les parcours sur la pile et les scans. La [fiche de soutenance](docs/E4-SOUTENANCE.md) donne le parcours de démonstration et les exercices. Les [références techniques](docs/E4-REFERENCES.md) décrivent les décisions. Les images GHCR ne sont construites qu'à la publication d'un tag `v*`. Pour valider la composition sans téléchargement, utiliser `$env:VERSION="verification"` puis `docker compose -f docker-compose.prod.yml config --quiet`. Un démarrage par images exige une version effectivement publiée. La vidéo et le lien de remise restent à compléter par l'équipe.
