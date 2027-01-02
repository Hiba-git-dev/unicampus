# E4 · État de vérification et reprise

**Revue du [run 53300097604](https://github.com/Hiba-git-dev/unicampus/actions/runs/53300097604)** — Les 147 tests unitaires, les deux intégrations PostgreSQL et les 61 tests Spring ont réussi sur GitHub avec Docker. JaCoCo Spring atteint 90,41 % (1 179/1 304). Le contrôle de persistance et des données initiales est passé. Le contact technique a répondu 200. Le test étudiant suivant a révélé un sujet JWT absent dans le Gateway. Ce constat a motivé le mapper Keycloak explicite et le rejet des jetons sans sujet. Trivy a également motivé la mise à jour du serveur et des dépendances. Les résultats locaux ci-dessous documentent le diagnostic initial.

**[Run 53300989333](https://github.com/Hiba-git-dev/unicampus/actions/runs/53300989333)** — Le test de bout en bout authentification, propriété, audit, délégation et débit passe sur le WAR réel. Les tests Java ont réussi, soit 149 pour le cœur et 62 pour les microservices (90,45 %). Le scan OWASP avec les flux publics du NIST a réussi pour le cœur et détecté des alertes sur les modules Spring. Conserver la [PR #46](https://github.com/Hiba-git-dev/unicampus/pull/46) en brouillon avant validation des autres contrôles, notamment SonarCloud et les scans.

**[Run d2a8811](https://github.com/Hiba-git-dev/unicampus/actions/runs/53301931918)** — Les tests Java et le scénario REST passent après la mise à jour Artemis et MongoDB. OWASP ne remonte plus ces deux composants au seuil critique. Il reste les composants Spring et Swagger UI. La requête corrélée et les contrôles Grafana ont abouti. Prometheus a rejeté le retour chariot dans la réponse du cœur et Keycloak a signalé des scopes inexistants. Les correctifs suivants ciblent ces deux points et le client Kafka intégré à WildFly.

## Version examinée

Après actualisation, `feature/F-33-securite-devops` correspond au SHA `8a0951fde659fc4c01278edaef0b9a68e1b3210e`. La cible `develop` est à `74dfc2a` et contient [#36](https://github.com/Hiba-git-dev/unicampus/pull/36). Seule la branche E4 reste hors de `develop` parmi les branches distantes observées. Un seul worktree local a été identifié. Les résultats ci-dessous décrivent la copie locale avant son envoi pour revue sur #46. Aucune variante métier propre au groupe n’a été identifiée dans les éléments fournis. Confirmer ce point avec l’encadrant.

| Membre | Historique hors fusions | Contrat vérifié |
|---|---|---|
| Hiba, E1 | 14 sur `develop`, dont `a7e7205`, `4048461` et `eb349c3` | Inscriptions, notes, délibérations, PDF et schéma PostgreSQL. E4 utilise les EJB et l’entité `DelegationNote` existante. |
| Fadoua, E2 | 9, dont `0d59fba`, `2944ecf` et `104c184` | Sessions, WebSocket, tableau de bord et exports. Les pages E4 partagent les tags, les traductions et le filtre CSRF. |
| Zakaria, E3 | 34, dont `f7b265b`, `59f5229` et `89637bf` | Contrats REST/SOAP, observabilité et événements. Les ports métier sont internes. Le §10 classe le Gateway en E3 et #42 en confie la sécurisation à E4. |
| Soulafa, E4 | 8 sur la branche, de `3327daf` à `8a0951f` | Identité, autorisations, audit, délégation, conteneurs et pipelines. Vérifier ensemble tout changement de route, de rôle ou de champ du jeton. |

### Diagnostic et changements par issue

| Issue ouverte, assignée à sousou0003 | Avant les compléments locaux | Apport local et premier contrôle |
|---|---|---|
| [#42](https://github.com/Hiba-git-dev/unicampus/issues/42) | Realm, Gateway, Jakarta Security et contrôles EJB. Parcours de gestion et de déconnexion incomplets. | Écrans d’administration, rôle par ressource, masquage des DTO, contrôles de session, exports et structure des pièces. Lancer `PorteeTest` et `GatewayTest`. |
| [#45](https://github.com/Hiba-git-dev/unicampus/issues/45) | Intercepteur et table présents. WildFly refuse l’ajout de la trace au premier appel de SERVICE. | Autorisation explicite de l’ajout interne, lecture ADMIN, filtres, curseur, export et tests SQL. Lancer `JournalTest` puis `deploy/smoke.sh`. |
| [#43](https://github.com/Hiba-git-dev/unicampus/issues/43) | Entité et requête de délégation existantes. Date et bornes insuffisamment exercées. | Horloge injectable, titulaire, chevauchement, saisie et dates limites. Lancer `DelegationTest` puis `PostgresSchemaIT`. |
| [#44](https://github.com/Hiba-git-dev/unicampus/issues/44) | Images, Compose, supervision, workflow de livraison et CI partielle. | Tests navigateur, volume, corrélation, couverture agrégée et scans obligatoires. Commencer par `docker compose config --quiet`. |

## Résultats reproductibles

**GitHub, avant modifications locales** — Le [job core](https://github.com/Hiba-git-dev/unicampus/actions/runs/53220476747/job/164809633368) et le [job microservices](https://github.com/Hiba-git-dev/unicampus/actions/runs/53220476747/job/164809633255) ont réussi. Le [job Docker](https://github.com/Hiba-git-dev/unicampus/actions/runs/53220476747/job/164809633075) échoue avec `WFLYEJB0364` sur `Journal.ajouter` lors de `GET /core/api/v1/etudiants/1`. Le correctif `cefff58` des trois anciens tests web reste en place. Le problème de répertoire de `08a7909` n’est plus l’erreur du dernier run. La validation Sonar ignorée à cette révision ne constitue pas un résultat favorable.

| Contrôle local | Résultat et portée |
|---|---|
| Java 21, Maven 3.9.11, `core clean verify` | **147 tests unitaires réussis**, WAR produit, 2 616 lignes sur 3 870, **67,60 %**. Failsafe ignore `AuditPostgresIT` et `PostgresSchemaIT` quand Docker est absent. La CI locale modifiée échouera si l’un des deux est ignoré. |
| Gateway seul, `verify` | **4 tests réussis** avec signature réelle sur clé de test, émetteur, audience, expiration, session, en-têtes et concurrence. Le test positif atteint une route inconnue après validation du JWT. |
| Réacteur Spring, `clean … verify -fae` | Les 11 modules ont été visités. **25 tests réussis**, dont les 4 du Gateway. Cinq classes échouent à l’initialisation de Testcontainers, `CatalogueIT`, `PretIT`, `NotificationIT`, `FactureIT` et `RM05Test`. `ConventionIT` n’est pas atteint. Les 7 modules réussis incluent le parent et les deux bibliothèques partagées. |
| JaCoCo Spring | `deploy/check-coverage.py` a mesuré **221/1 304 lignes, 16,95 %** sur cette exécution interrompue. Contrôle à 60 % en échec. Recalculer avec Docker et compléter les tests si nécessaire. |
| Statique | Compose de développement avec les deux fichiers d’environnement, Compose par images, cohérence de génération, syntaxe Bash, Python, JSON, YAML, présence CSRF dans les formulaires POST et `git diff --check` réussis. |
| Docker Desktop | Moteur Linux indisponible, canal `dockerDesktopLinuxEngine` absent. Échec WSL `REGDB_E_CLASSNOTREG` au démarrage observé. `up` et `ps` ne peuvent pas joindre le serveur. Aucun volume existant supprimé. |
| Livraison | Aucun tag, envoi d’image ou déploiement lors de cette vérification. SonarCloud, OWASP et Trivy restent à exécuter sur cette version. |

## Matrice fonctionnelle et sécurité

« Test » indique un contrôle local réussi, « code » une inspection ou une configuration. Une vérification en pile réelle reste nécessaire lorsque la dernière colonne le signale. Voir les [références par révision](E4-REFERENCES.md).

| Exigence | Preuve disponible | Reste à vérifier |
|---|---|---|
| F-33 | `SecuriteServletTest`, `AdministrationResource` et `Administration`. Établissements et filières en création et modification. Le lien comptes ouvre la console Keycloak avec son API d’administration. | Tester le changement de rôle d’un compte fictif, renouveler sa session, vérifier les droits de la console. Attribuer un seul rôle métier et le bon identifiant universitaire. |
| F-34 | `JournalTest` et `SecuriteServletTest`. Recherche exacte par acteur, action et résultat. Pages de 50, export JSON jusqu’à 1 000 lignes par appel avec `avant`. | Vérifier l’export sur WildFly et un refus après rollback. |
| F-35 | `RM08Test` et `DelegationTest`. Contrôles 0, 1, 30, 31 jours, passé, auto-délégation, mauvais titulaire, mauvais module, dates inclusives et chevauchement. | Rejouer une saisie déléguée et le verrou après délibération avec le WAR. |
| RM-08, S-17 | `Audit.tracer`, `Journal.ajouter` en `REQUIRES_NEW`, `ControleWeb` et [droits SQL](../db/audit.sql). Acteur, action, cible, date, IP, résultat. Le compte applicatif peut insérer certaines colonnes et lire. L’EJB réserve la lecture à ADMIN. | Vérifier les refus du conteneur et les traces après retour arrière. Une opération refusée peut produire une trace métier et une trace HTTP. Un échec avant le WAR ne passe pas par son intercepteur. |
| S-01 | Realm `unicampus` et client `unicampus-web`, échange de code et relais du jeton. | Connexion, déconnexion et retour Keycloak avec `check-browser.py`. |
| S-02 | `Authentification` implémente `HttpAuthenticationMechanism`, avec `@DeclareRoles` et `@RolesAllowed`. Le Gateway assure la connexion OIDC commune au portail et le WAR authentifie les Bearer. | Écart à justifier au §8.1, qui cite `@OpenIdAuthenticationMechanismDefinition` ou un formulaire dans le cœur. Valider ce choix avec l’encadrant. |
| S-03 | `GatewayTest`, jose4j dans le WAR et serveurs de ressources Spring. Émetteur public `http://localhost:8180/realms/unicampus`, clés sur `keycloak:8080`, audience `unicampus-api`. | Refaire 401 pour jeton expiré, mauvaise signature, émetteur et audience sur chaque service. |
| S-04 | `ControleWebTest` et `PorteeTest`. `unicampus-services` en `client_credentials`, accès au seul contact par GET. Rôle SERVICE exclu des notifications utilisateur. | Valider l’appel authentifié du service de notifications au WAR et les champs `email`, `etudiantId`. |
| S-05 | Realm configuré pour 12 caractères, protection après 5 échecs, verrouillage temporaire. Aucun compte métier local hors Keycloak identifié. | Tester avec un compte jetable et vérifier la récupération après délai. |
| S-06 | `@RolesAllowed`, `ExamensServletTest`, `InscriptionsServletTest`, `ControleWebTest` et `PorteeTest`. ADMIN sans notes, SCOLARITE sans saisie, responsables dans leur filière, comptable et bibliothèque sans données académiques. | Vérifier les 7 rôles sur les routes et les exports déployés. |
| S-07 | `Acces` croise le sujet, l’inscription validée, le module et la délégation. Contrôles serveur des URL, de la séance WebSocket et des filtres du tableau de bord. | Rejouer 403 et trace avec deux étudiants, puis vérifier le WebSocket autorisé et refusé. |
| S-08 | DTO filtrés dans `EtudiantService` et `NoteService`. Tests de contact technique, enseignant et notes publiées. | Inspecter les réponses JSON et PDF dans le navigateur et les API E3. |
| S-09 | `CsrfFilter` et tags partagés pour les POST JSP. Les API sans session utilisent Bearer. | Tester en navigateur le rejet de la déconnexion sans jeton CSRF. |
| S-10 | Sorties dynamiques échappées dans `securite.jsp` et `accueil.jsp`. | Vérifier le rendu des caractères spéciaux sur formulaires, chat et exports. |
| S-11 | Filtres et recherches avec paramètres JPA, Criteria et SQL paramétré. JPQL du tableau de bord désormais fixe. | Vérifier le comportement des filtres combinés en base et poursuivre la revue du périmètre partagé. |
| S-12 | `SecurityHeadersFilterTest` et CSP, nosniff, DENY, HSTS. | Contrôler les réponses finales du proxy, y compris erreurs et redirections. |
| S-13 | HTTPS sur 8443, cookies Secure, HttpOnly, SameSite. Certificat autosigné. | Keycloak en HTTP local et échanges internes HTTP. Généraliser TLS avant exposition et vérifier les deux cookies. |
| S-14 | `RequetesTest`, fenêtre glissante par sujet, 100 succès simultanés maximum, libération à 60 s. | Confirmer le 101e en 429. État en mémoire prévu pour un Gateway unique. |
| S-15 | `PieceJustificativeServiceTest`, plafond 10 Mio, signatures, lecture OpenPDF ou ImageIO, cas tronqués, UUID et stockage hors web. | Dépôt réel et recréation du conteneur avec `check-volume.sh`. Le contrôle de structure ne remplace pas une analyse antivirus. |
| S-16 | `.env` ignoré et absent de l’historique. Recherche ciblée dans 83 commits et la copie locale sans correspondance pour les clés privées, certains jetons, JWT et identifiants dans les URL. | Cette recherche ne détecte pas tout mot de passe arbitraire. Compléter par un scanner de secrets et renouveler tout secret exposé. |
| S-18 | `ci.yml` bloque les vulnérabilités de score CVSS ≥ 9 et les images signalées CRITICAL. | Exécuter, corriger et documenter toute exception. Aucune conclusion sur l’absence de vulnérabilités. |

## Vérification PostgreSQL indépendante

Le moteur Docker local étant indisponible, les deux méthodes de test de `PostgresSchemaIT` et `AuditPostgresIT` ont aussi été exécutées avec assertions actives sur **PostgreSQL 16.16 natif**. Un lanceur temporaire a remplacé uniquement la fourniture des paramètres de connexion, dans des copies de test hors du dépôt. Les scénarios, les requêtes et les assertions du projet ont été conservés. Les [binaires Windows de test](https://repo.maven.apache.org/maven2/io/zonky/test/postgres/embedded-postgres-binaries-windows-amd64/16.16.0/) ont été vérifiés par somme SHA-256. Serveur limité à la boucle locale, port et mot de passe aléatoires, base neuve puis arrêt du serveur.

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
| D-04 | Huit commits E4 avec préfixe et références d’issues. | Découper les compléments locaux selon les propositions plus bas. |
| D-05 | Issues #42 à #45 ouvertes et affectées. | Vérifier une issue par fonctionnalité et la liaison au Kanban GitHub Projects. |
| D-06 | Aucun tag observé. | Coordonner `v0.1.0` en S4, `v0.2.0` en S6 et `v1.0.0` à la remise, avec notes de version. Signaler tout jalon manqué. |
| CI §9.2 | [Workflow](../.github/workflows/ci.yml) sur PR et push `develop`, Maven, JaCoCo, Failsafe, SonarCloud, OWASP et Trivy sur les neuf images. | Configurer les projets SonarCloud `unicampus-core` et `unicampus-microservices`, la variable `SONAR_ORG` et le secret `SONAR_TOKEN`. Le secret `NVD_API_KEY` est facultatif. Sans clé, Dependency-Check utilise les [flux publics NVD 2.0](https://nvd.nist.gov/vuln/data-feeds) avec le même seuil CVSS. |
| D-07 | [Livraison](../.github/workflows/release.yml) sur `v*`, neuf images GHCR par version et SHA. | Vérifier les permissions de publication et la visibilité des paquets avant un vrai jalon. |
| D-08 | [Compose par images](../docker-compose.prod.yml) synchronisé avec la source, sans construction, `VERSION` obligatoire. | Utiliser un tag publié. Le mode par images conserve la configuration locale de démo. Durcir l’environnement avant exposition. |
| D-09 | Dockerfiles multi-étapes, comptes non-root, WAR sous WildFly. | Vérifier les neuf identités d’exécution et l’écriture sur le volume monté. |
| D-10 | Compose validé, réseaux frontend/backend/data, volumes et contrôles de santé. MailHog et cœur attendus par les notifications. | Essayer sur machine vierge. Bases PostgreSQL distinctes `core`, `library`, `internship`, `tuition` et `keycloak`. Les trois domaines E3 partagent le rôle `campus_services`. MongoDB pour les notifications. |
| D-11 | `Demonstration` sur base initialement vide, realm avec les comptes du [README](../README.md). | Contrôler 4 établissements, 30 enseignants et 500 étudiants avant et après recréation. La garde sur `Personne` évite le réensemencement et ne répare pas une base partielle. |
| D-12 | Actuator, santé du WAR, métriques `/core/interne/metrics`, neuf cibles Prometheus. | Confirmer les réponses des neuf applications et le refus de la route interne via le portail. |
| D-13 | Grafana et Prometheus provisionnés, panneaux débit, latence, erreurs et `campus_jms_messages`. | Vérifier les compteurs Artemis avec une file alimentée et valider les panneaux. |
| D-14 | `RequetesTest` et `CorrelationFilter`, corrélation dans le MDC Spring et objet JSON de `LoggingFilter`. | `check-stack.sh` doit retrouver le même identifiant dans deux services. Le préfixe console de WildFly peut entourer le JSON. Vérifier le format collecté. |

## Relancer les contrôles

Depuis la racine sous PowerShell avec Java 21. Sur ce poste Maven est dans le cache du wrapper. Avec une installation classique, la première ligne suffit pour trouver Maven.

```powershell
$mvn = (Get-Command mvn.cmd -ErrorAction SilentlyContinue).Source
if (-not $mvn) {
    $mvn = (Get-ChildItem "$HOME/.m2/wrapper" -Recurse -Filter mvn.cmd | Select-Object -First 1).FullName
}
docker desktop start
docker version
docker compose config --quiet
python deploy/compose-prod.py --check
$env:VERSION = "verification"
docker compose -f docker-compose.prod.yml config --quiet
& $mvn -B -ntp -f core/pom.xml clean verify
& $mvn -B -ntp -fae -f microservices/pom.xml clean org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent verify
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

Le premier appel technique du script doit passer de 500 à 200. Vérifier ensuite le 403 sur le dossier d’autrui, les droits du délégué, l’invisibilité avant publication, le 409 après délibération, l’audit filtré et le 429 après cent requêtes. Le chemin de stockage doit être `/opt/jboss/wildfly/standalone/data/uploads` dans le Dockerfile, `UNICAMPUS_UPLOAD_DIR` et le volume `pieces`. Le WAR réel utilise `java:jboss/datasources/UniCampusDS` et le topic `UniCampusEvents`.

## Plan de revue par issue

- `fix(audit): autoriser la trace interne et contrôler les privilèges SQL (#45)`
- `feat(admin): gérer les structures, filtrer et exporter le journal (#42 #45)`
- `fix(security): filtrer dossiers, notes et exports selon le périmètre (#42)`
- `fix(upload): vérifier la structure des pièces avant stockage (#42)`
- `feat(delegation): contrôler la période et le titulaire avec une horloge injectable (#43)`
- `test(gateway): vérifier les jetons, la corrélation et les sessions (#42)`
- `ci: vérifier les volumes, la couverture, la supervision et les scans (#44)`
- `docs: décrire les contrôles et préparer la soutenance E4 (#44)`

**Points à discuter sur #46**

> Le dernier run publié échoue sur l’écriture d’audit depuis le compte SERVICE. J’ai préparé localement le correctif EJB, renforcé le périmètre des notes et des dossiers, ajouté les écrans E4 et étendu les contrôles Docker et CI. Les tests unitaires du cœur et du Gateway passent. Les privilèges SQL et les dates de délégation ont aussi été vérifiés sur PostgreSQL natif. Le moteur Docker local est indisponible et la couverture mesurée côté Spring reste sous 60 %. Gardons la PR en brouillon jusqu’au passage complet. Hiba, merci de vérifier le contrat de délibération. Fadoua, merci de vérifier les parcours de session et les exports. Zakaria, merci de confirmer les routes, les claims et la corrélation du service de notifications.
