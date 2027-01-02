# E4 · État de vérification et reprise

La [PR #46](https://github.com/Hiba-git-dev/unicampus/pull/46) reste en brouillon sur `feature/F-33-securite-devops` vers `develop`. Les [contrôles de la PR](https://github.com/Hiba-git-dev/unicampus/pull/46/checks) font foi pour le dernier commit. Une réussite de Maven ne valide ni les scans ni SonarCloud.

## Périmètre de l’intégration

La cible examinée, `develop` à `74dfc2a`, contient la [PR #36](https://github.com/Hiba-git-dev/unicampus/pull/36). Les chiffres du tableau concernent les révisions examinées, hors fusions. Confirmer la variante du groupe auprès de l’encadrant.

| Membre | Historique hors fusions | Contrat vérifié |
|---|---|---|
| Hiba, E1 | 14 sur `develop`, dont `a7e7205`, `4048461` et `eb349c3` | Inscriptions, notes, délibérations, PDF et schéma PostgreSQL. E4 utilise les EJB et l’entité `DelegationNote` existante. |
| Fadoua, E2 | 9, dont `0d59fba`, `2944ecf` et `104c184` | Sessions, WebSocket, tableau de bord et exports. Les pages E4 partagent les tags, les traductions et le filtre CSRF. |
| Zakaria, E3 | 34, dont `f7b265b`, `59f5229` et `89637bf` | Contrats REST/SOAP, observabilité et événements. Les ports métier sont internes. Le §10 classe le Gateway en E3 et #42 en confie la sécurisation à E4. |
| Soulafa, E4 | 26 sur la branche au contrôle `b57fb38` | Identité, autorisations, audit, délégation, conteneurs et pipelines. Vérifier ensemble tout changement de route, de rôle ou de champ du jeton. |

### Diagnostic et changements par issue

| Issue ouverte, assignée à sousou0003 | État initial | Compléments E4 et vérification |
|---|---|---|
| [#42](https://github.com/Hiba-git-dev/unicampus/issues/42) | Realm, Gateway, Jakarta Security et contrôles EJB. Parcours de gestion et de déconnexion incomplets. | Écrans d’administration, rôle par ressource, masquage des DTO, contrôles de session, exports et structure des pièces. Lancer `PorteeTest` et `GatewayTest`. |
| [#45](https://github.com/Hiba-git-dev/unicampus/issues/45) | Intercepteur et table présents. WildFly refuse l’ajout de la trace au premier appel de SERVICE. | Autorisation explicite de l’ajout interne, lecture ADMIN, filtres, curseur, export et tests SQL. Lancer `JournalTest` puis `deploy/smoke.sh`. |
| [#43](https://github.com/Hiba-git-dev/unicampus/issues/43) | Entité et requête de délégation existantes. Date et bornes insuffisamment exercées. | Horloge injectable, titulaire, chevauchement, saisie et dates limites. Lancer `DelegationTest` puis `PostgresSchemaIT`. |
| [#44](https://github.com/Hiba-git-dev/unicampus/issues/44) | Images, Compose, supervision, workflow de livraison et CI partielle. | Tests navigateur, volume, corrélation, couverture agrégée et scans obligatoires. Commencer par `docker compose config --quiet`. |

## Résultats reproductibles

| Exécution | Résultats |
|---|---|
| [Avant correction](https://github.com/Hiba-git-dev/unicampus/actions/runs/53220476747/job/164809633075) | WildFly refusait l’ajout au journal du premier appel SERVICE. Les corrections suivantes ont aussi rétabli le sujet JWT, les scopes OIDC et les fins de lignes des métriques Prometheus. |
| [Pile complète sur GitHub à e724d12](https://github.com/Hiba-git-dev/unicampus/actions/runs/53303127200/job/165073235997) | 213 tests Java sur les deux modules. Initialisation, volume, REST, audit, délégation, 429, Grafana, corrélation et connexion du navigateur réussis. Le contrôle Trivy a ensuite échoué. |
| [Contrôle à b57fb38](https://github.com/Hiba-git-dev/unicampus/actions/runs/53308165452) | Avec Docker Desktop Linux, Java 21 et Maven 3.9.11, 150 tests du cœur et 76 tests Spring ont réussi localement sans omission. Les deux jobs Maven GitHub ont également réussi. Le [job Docker](https://github.com/Hiba-git-dev/unicampus/actions/runs/53308165452/job/165089041587) a validé les neuf UID, le volume, les contrôles REST, la supervision et le navigateur. Trivy a bloqué le job. |
| Après remplacement du composant Swagger UI | **232 tests locaux**. Cœur avec 148 tests unitaires et deux intégrations PostgreSQL, JaCoCo **2 626/3 870 (67,86 %)**. Spring avec 82 tests, dont les intégrations PostgreSQL et MongoDB, JaCoCo **1 221/1 346 (90,71 %)**. Le seuil de chaque rapport est de 60 %. Les vérifications OpenAPI portent sur les quatre services REST. |
| Statique | Validation des deux variantes Compose, du fichier exemple, de la génération, des scripts Bash, du YAML, des JSON, de la syntaxe Python et des formulaires POST avec jeton CSRF. |

**Premier téléchargement des images.** Un délai de récupération de PostgreSQL puis de MongoDB a interrompu les premières exécutions Testcontainers. Une fois les images disponibles, les modules ont été revérifiés avec les conteneurs réels. Les étapes Maven, la pile Compose complète et les scanners fournissent trois preuves distinctes.

## Matrice fonctionnelle et sécurité

Les preuves issues de Compose renvoient à la pile GitHub de `b57fb38`. Les tests OpenAPI ont été ajoutés ensuite. Voir les [références par révision](E4-REFERENCES.md).

| Exigence | Preuve disponible | Reste à vérifier |
|---|---|---|
| F-33 | Sur WildFly, ADMIN lit les quatre établissements et les filières. Refus 403 pour l’étudiant et l’enseignant. Écrans de modification et lien vers Keycloak. | Tester le changement de rôle sur un compte fictif, puis renouveler sa session et vérifier les droits. |
| F-34 | Export ADMIN 200, étudiant 403. Le scénario vérifie les traces REFUS avec acteur et IP et la trace de délégation. Les pages utilisent le curseur `avant`. | Tester la pagination sur plus de 1 000 traces. |
| F-35 | Délégation réelle entre enseignants, accès au module autorisé, autre étudiant refusé, note publiée après délibération et nouvelle écriture refusée en 409. `DelegationTest` couvre les bornes de 1 à 30 jours. | Les bornes calendaires sont exercées avec une horloge de test et une requête en base. |
| RM-08, S-17 | `Audit.tracer`, `Journal.ajouter` en `REQUIRES_NEW`, `ControleWeb` et [droits SQL](../db/audit.sql). Acteur, action, cible, date, IP, résultat. Le compte applicatif peut insérer certaines colonnes et lire. L’EJB réserve la lecture à ADMIN. | Vérifier les refus du conteneur et les traces après retour arrière. Une opération refusée peut produire une trace métier et une trace HTTP. Un échec avant le WAR ne passe pas par son intercepteur. |
| S-01 | `check-browser.py` valide le trajet complet du code OIDC, le dossier personnel, la déconnexion et la demande de reconnexion. | Répéter avec les comptes de soutenance. |
| S-02 | `Authentification` implémente `HttpAuthenticationMechanism`, avec `@DeclareRoles` et `@RolesAllowed`. Le Gateway assure la connexion OIDC commune au portail et le WAR authentifie les Bearer. | Écart à justifier au §8.1, qui cite `@OpenIdAuthenticationMechanismDefinition` ou un formulaire dans le cœur. Valider ce choix avec l’encadrant. |
| S-03 | `GatewayTest` et `IntegrationTest` contrôlent 401 sur signature, expiration, émetteur ou audience incorrects, sur le Gateway et les quatre routes GET documentées. Le WAR exige aussi un sujet. | Compléter par la vérification directe des mêmes cas sur le WAR isolé. |
| S-04 | La requête réelle avec `client_credentials` reçoit 200 sur le contact, 403 sur le dossier et les notes. `NotificationIT` utilise MongoDB réel et un cœur simulé. | Vérifier un courriel de bout en bout avec MailHog. |
| S-05 | Realm configuré pour 12 caractères, protection après 5 échecs, verrouillage temporaire. Aucun compte métier local hors Keycloak identifié. | Tester avec un compte jetable et vérifier la récupération après délai. |
| S-06 | `smoke.sh` utilise les sept rôles. Les contrôles couvrent notamment ADMIN sans notes, les refus sur le dossier et la délibération par le responsable. | Compléter la matrice des exports pour chaque rôle. |
| S-07 | Dossier et URL de notes d’un autre étudiant refusés, dossier personnel accessible. Les refus sont tracés. | Vérifier les deux cas WebSocket sur le portail. |
| S-08 | DTO filtrés dans `EtudiantService` et `NoteService`. Tests de contact technique, enseignant et notes publiées. | Inspecter les réponses JSON et PDF dans le navigateur et les API E3. |
| S-09 | Le navigateur reçoit 403 sur une déconnexion sans jeton CSRF. Le formulaire légitime clôt la session. | Rejouer ce contrôle à chaque nouveau formulaire. |
| S-10 | Sorties dynamiques échappées dans `securite.jsp` et `accueil.jsp`. | Vérifier le rendu des caractères spéciaux sur formulaires, chat et exports. |
| S-11 | Filtres et recherches avec paramètres JPA, Criteria et SQL paramétré. JPQL du tableau de bord désormais fixe. | Vérifier le comportement des filtres combinés en base et poursuivre la revue du périmètre partagé. |
| S-12 | `check-browser.py` contrôle CSP, nosniff, DENY et HSTS sur le dossier via le Gateway. | Vérifier les erreurs et redirections séparément. |
| S-13 | Portail sur 8443 et vérification des cookies SESSION et JSESSIONID, Secure, HttpOnly et SameSite dans Chrome. | Keycloak et trafic interne HTTP de démonstration. Généraliser TLS et utiliser des certificats de confiance avant exposition. |
| S-14 | 100 réponses 200 puis 429 sur le même sujet, autre utilisateur toujours autorisé. Concurrence et expiration couvertes dans `RequetesTest`. | Le compteur en mémoire est adapté à une seule instance. |
| S-15 | PDF invalide et tronqué refusés en 415, relevé valide déposé en 201. Le test de volume retrouve son témoin après recréation du cœur. | Le contrôle de structure ne remplace pas une analyse antivirus. |
| S-16 | `.env` ignoré et absent de l’historique. Recherche ciblée dans 101 commits et la copie locale sans correspondance pour les clés privées, certains jetons, JWT et identifiants dans les URL. | Cette recherche ne détecte pas tout mot de passe arbitraire. Compléter par un scanner de secrets et renouveler tout secret exposé. |
| S-18 | OWASP avec CVSS ≥ 9 et Trivy CRITICAL bloquent sur les composants Spring. Voir la [revue des avis](E4-REFERENCES.md). | Revalider les versions corrigées sur les deux scanners. Aucune exception automatique. |

## Vérification PostgreSQL indépendante

Avant le redémarrage de Docker Desktop, les deux méthodes de test de `PostgresSchemaIT` et `AuditPostgresIT` ont aussi été exécutées avec assertions actives sur **PostgreSQL 16.16 natif**. Un lanceur temporaire a remplacé uniquement la fourniture des paramètres de connexion, dans des copies de test hors du dépôt. Les scénarios, les requêtes et les assertions du projet ont été conservés. Les [binaires Windows de test](https://repo.maven.apache.org/maven2/io/zonky/test/postgres/embedded-postgres-binaries-windows-amd64/16.16.0/) ont été vérifiés par somme SHA-256. Serveur limité à la boucle locale, port et mot de passe aléatoires, base neuve puis arrêt du serveur.

- **Audit réussi** avec le vrai script `db/audit.sql`. Le compte `campus_core` peut insérer et lire. Le serveur oppose SQLSTATE 42501 à UPDATE, DELETE, TRUNCATE et DROP TABLE.
- **Schéma réussi** avec Hibernate et PostgreSQL. Pour le module délégué, la requête renvoie 0, 1, 1, 0 aux jours −1, 0, 29 et 30. Elle renvoie toujours zéro pour l’autre module. Le test couvre également les requêtes nommées, Criteria et le verrou optimiste.
- **Tableau de bord vérifié en base** avec un profil de test injecté. Une note publiée et une note en attente sont enregistrées. Le responsable voit le taux du seul module publié de sa filière. Le second profil, rattaché à un autre identifiant de filière, ne voit aucun taux.
- Cette vérification ne démarre pas WildFly. Elle ne remplace ni les deux rapports Testcontainers ni l’essai de rollback EJB dans le portail.

## Matrice DevOps

| Exigence | Preuve disponible | Reste à faire |
|---|---|---|
| D-01 | Monorepo GitHub de l’équipe. | Confirmer la création en semaine 1 et la présence de l’enseignant comme collaborateur. |
| D-02 | `main` signalée protégée, `develop` et branches de fonctionnalités. | Confirmer les règles de protection et les branches `fix/…` avec le propriétaire. |
| D-03 | #36 fusionnée, #46 en brouillon. | Exiger une CI verte et une approbation d’un autre membre. Interdire les push directs sur `main`. |
| D-04 | Commits E4 avec préfixes et références aux issues #42 à #45. | Maintenir la traçabilité des prochains correctifs. |
| D-05 | Issues #42 à #45 ouvertes et affectées. | Vérifier une issue par fonctionnalité et la liaison au Kanban GitHub Projects. |
| D-06 | Aucun tag observé. | Coordonner `v0.1.0` en S4, `v0.2.0` en S6 et `v1.0.0` à la remise, avec notes de version. Signaler tout jalon manqué. |
| CI §9.2 | [Workflow](../.github/workflows/ci.yml) sur PR et push `develop`, Maven, JaCoCo, Failsafe, SonarCloud, OWASP et Trivy sur les neuf images. | Configurer les projets SonarCloud `unicampus-core` et `unicampus-microservices`, la variable `SONAR_ORG` et le secret `SONAR_TOKEN`. Le secret `NVD_API_KEY` est facultatif. Sans clé, Dependency-Check utilise les [flux publics NVD 2.0](https://nvd.nist.gov/vuln/data-feeds) avec le même seuil CVSS. |
| D-07 | [Livraison](../.github/workflows/release.yml) sur `v*`, neuf images GHCR par version et SHA. | Vérifier les permissions de publication et la visibilité des paquets avant un vrai jalon. |
| D-08 | [Compose par images](../docker-compose.prod.yml) synchronisé avec la source, sans construction, `VERSION` obligatoire. | Utiliser un tag publié. Le mode par images conserve la configuration locale de démo. Durcir l’environnement avant exposition. |
| D-09 | Les neuf applications s’exécutent avec un UID différent de zéro. Le WAR peut écrire sur le volume monté. | Revalider en cas de changement d’image de base. |
| D-10 | Compose validé, réseaux frontend/backend/data, volumes et contrôles de santé. MailHog et cœur attendus par les notifications. | Essayer sur machine vierge. Bases PostgreSQL distinctes `core`, `library`, `internship`, `tuition` et `keycloak`. Les trois domaines E3 partagent le rôle `campus_services`. MongoDB pour les notifications. |
| D-11 | 4 établissements, 30 enseignants et 500 étudiants avant et après recréation du cœur. | La garde sur Personne évite le réensemencement et ne répare pas une base partielle. |
| D-12 | Les neuf cibles Prometheus sont actives. Le Gateway refuse la lecture du chemin interne du cœur avec une session étudiante. | Contrôler de nouveau après ajout d’une cible. |
| D-13 | Grafana répond avec au moins quatre panneaux et Prometheus retourne au moins trois séries de compteurs JMS. | Observer le débit et les files pendant un envoi métier. |
| D-14 | Le même identifiant apparaît dans les journaux du Gateway et de notification-service après un appel authentifié. | Vérifier le format collecté, notamment le préfixe de console WildFly. |

## Relancer les contrôles

Depuis la racine sous PowerShell avec Java 21. Sur ce poste Maven est dans le cache du wrapper. Avec une installation classique, la première ligne suffit pour trouver Maven.

```powershell
$mvn = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
if (-not $mvn) {
    $mvn = (Get-ChildItem "$HOME/.m2/wrapper" -Recurse -Filter mvn.cmd | Select-Object -First 1).FullName
}
docker desktop start
docker version
docker pull postgres:16
docker pull mongo:7
docker compose config --quiet
python deploy/compose-prod.py --check
$env:VERSION = "verification"
docker compose -f docker-compose.prod.yml config --quiet
& $mvn -B -ntp -f core/pom.xml clean verify
& $mvn -B -ntp -fae -f microservices/pom.xml clean org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent verify
python deploy/check-tests.py core
python deploy/check-tests.py microservices
& $mvn -B -ntp -N -f microservices/pom.xml dependency:copy "-Dartifact=org.jacoco:org.jacoco.cli:0.8.14:jar:nodeps" "-DoutputDirectory=$env:TEMP"
python deploy/check-coverage.py "$env:TEMP/org.jacoco.cli-0.8.14-nodeps.jar"
git diff --check
```

Pour les essais de bout en bout, attendre que `docker version` affiche le **serveur**. Si WSL reste indisponible, vérifier l’installation Windows de WSL et Docker Desktop avec les droits appropriés. Éviter toute réinitialisation des volumes. Les deux tests PostgreSQL doivent avoir `skipped=0` dans `core/target/failsafe-reports`.

Choisir un projet Compose neuf et des ports libres. Le nom ci-dessous convient uniquement s’il ne contient pas déjà des données. Ne jamais lancer le scénario de délibération sur la base d’un autre membre.

```powershell
$env:COMPOSE_PROJECT_NAME = "unicampus-e4-verification"
if (-not (Test-Path .env)) { python deploy/init-env.py }
docker compose up -d --build --wait --wait-timeout 400
docker compose ps
```

Dans Bash avec Docker, GNU date, curl, jq, Python, Playwright et Chrome sur la même machine, conserver le nom du projet. Charger uniquement son propre `.env` généré et vérifié. Le test de volume recrée le conteneur du cœur, puis le test métier écrit une note fictive. Une deuxième exécution complète nécessite une nouvelle base de démonstration.

```bash
export COMPOSE_PROJECT_NAME=unicampus-e4-verification
set -a
source .env
set +a
E4_TEST_ISOLE=1 bash deploy/check-volume.sh
bash deploy/smoke.sh
bash deploy/check-stack.sh
python3 deploy/check-browser.py
```

Le premier appel technique du script doit répondre 200. Vérifier ensuite le 403 sur le dossier d’autrui, les droits du délégué, l’invisibilité avant publication, le 409 après délibération, l’audit filtré et le 429 après cent requêtes. Le chemin de stockage doit être `/opt/jboss/wildfly/standalone/data/uploads` dans le Dockerfile, `UNICAMPUS_UPLOAD_DIR` et le volume `pieces`. Le WAR réel utilise `java:jboss/datasources/UniCampusDS` et le topic `UniCampusEvents`.

## Points à discuter sur la PR

> Le parcours de connexion, le contrôle du dossier, la délégation, le journal et la supervision ont été exercés sur la pile Docker. Les tests Maven passent. Gardons la PR en brouillon jusqu’à résolution des alertes de sécurité et validation de SonarCloud. Hiba, merci de vérifier la délibération. Fadoua, merci de relire les parcours de session et les exports. Zakaria, merci de confirmer les routes, la documentation OpenAPI et la corrélation des notifications.
