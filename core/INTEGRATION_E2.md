# Couche web & temps réel — Bloc E2 (`core`)

Document de référence pour l'équipe UniCampus. Périmètre E2 d'après la
section 10 du cahier des charges : Servlets, Filters, JSP/JSTL, i18n,
WebSocket, F-28 à F-32 et tableau de bord, plus l'affichage des
notifications temps réel (F-26) indiqué dans le README.

La couche web vit dans le même WAR que le cœur métier : les Servlets
appellent directement les services EJB du bloc E1 et placent des DTO dans
la requête. Aucune entité JPA n'est exposée aux JSP. L'API REST `/api/v1`
reste inchangée pour E4, les microservices et les tests.

## État actuel : squelette web

- `AccueilServlet` (`""` et `/accueil`) : page d'accueil, utilisateur et
  rôles courants, menu adapté au rôle.
- `LangueServlet` (`/langue?lang=fr|en&redirect=/...`) : bascule FR/EN
  conservée en session, redirection locale uniquement.
- Layout commun en tag personnalisé `WEB-INF/tags/layout.tag`, champ CSRF
  en tag `WEB-INF/tags/csrf-field.tag`, pages d'erreur 403/404/500.
- i18n : `ma/unicampus/core/web/i18n/messages_fr.properties` et
  `messages_en.properties`, consommés par `fmt:setLocale`,
  `fmt:setBundle` et `fmt:message`. Aucun scriptlet, aucun texte en dur
  dans les JSP.
- CSS local dans `assets/css/unicampus.css`, aucune ressource externe.

## Chaîne de filtres (ordre déclaré dans `WEB-INF/web.xml`)

1. `EncodingFilter` — UTF-8 en entrée et en sortie.
2. `LoggingFilter` — méthode, chemin, statut, durée, utilisateur. La
   chaîne de requête n'est jamais journalisée.
3. `SecurityHeadersFilter` — en-têtes S-12 : CSP `default-src 'self'`
   (WebSocket de même origine autorisé pour F-26/F-28/F-29),
   `X-Content-Type-Options`, `X-Frame-Options`, HSTS, `Referrer-Policy`,
   `Permissions-Policy`.
4. `LocaleFilter` — langue de session, sinon navigateur, sinon français ;
   exposée aux JSP sous l'attribut `locale`.
5. `CsrfFilter` — jeton de session exposé aux JSP sous `csrfToken`,
   vérifié sur chaque POST web (S-09). `/api/v1`, `/ws/*` et `/assets/`
   sont exclus. Chaque formulaire POST doit inclure `<uc:csrf-field/>`.

`AppContextListener` (`@WebListener`) trace le démarrage et l'arrêt de la
couche web.

## Sécurité : répartition avec E4

E2 fournit CSRF (S-09), échappement des sorties (S-10), en-têtes (S-12)
et le menu par rôle. L'authentification Keycloak / Jakarta Security, le
mapping des rôles déclarés dans `web.xml` et le contrôle d'accès côté
serveur (S-06, S-07) relèvent d'E4. `CurrentUser` lit uniquement le
principal et les rôles déjà validés par le conteneur.

## Suite du bloc, dans l'ordre

1. Pages du cœur sur les services E1 : étudiants et recherche paginée
   (F-05), dossier et upload multipart (F-04, `@EJB
   PieceJustificativeService`), catalogue et planning, inscription
   multi-étapes (`@Stateful InscriptionWizardBean`, une instance par
   session HTTP), examens, notes, délibération et documents PDF.
2. Classe virtuelle F-28/F-29 : nécessite, avec E1, un mode virtuel pour
   `Seance` ainsi que les entités de présence et de message de chat.
   Endpoint WebSocket authentifié, appel automatique, liste des présents
   en direct, historique persisté, refus des étudiants non inscrits.
3. Notifications temps réel F-26 : badge et liste dans l'interface, selon
   le contrat d'événement convenu avec E3 (`notification-service`).
4. Tableau de bord F-30/F-31/F-32 : indicateurs, filtres par
   établissement, filière, semestre et période, graphiques locaux,
   exports Excel et PDF respectant les filtres et les rôles.

## Tests

Tests unitaires du squelette dans
`core/src/test/java/ma/unicampus/core/web/` : jeton CSRF, filtre CSRF
(403 sans jeton, exclusion de l'API), en-têtes de sécurité, résolution de
la langue, refus des redirections ouvertes.

```bash
cd core
mvn test
```
