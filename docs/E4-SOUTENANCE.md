# Soulafa · Défendre la sécurité et le déploiement

**Fil conducteur** — « Je vais suivre la même demande depuis le navigateur jusqu’au journal. Le rôle donne un droit général. Le service vérifie ensuite sur quel étudiant et quel module ce droit s’exerce. »

## Lire la CI devant le jury

Ouvrir [les contrôles de la PR](https://github.com/Hiba-git-dev/unicampus/pull/46/checks) et le résumé Docker. Montrer séparément le démarrage de la pile, les tests HTTP et navigateur, puis Trivy. Expliquer pourquoi la CI bloque encore si un scan signale une dépendance critique ou si SonarCloud ne peut pas calculer sa note. Montrer les [versions et avis](E4-REFERENCES.md). Une exécution Maven réussie ne démontre pas l’absence de vulnérabilité.

## Préparer la répétition

Suivre le [lancement](../README.md) et les [contrôles](E4-VERIFICATION.md). Utiliser une pile isolée avec données fictives neuves, un certificat de développement déjà accepté et des profils de navigateur **distincts**. Préparer les comptes `etudiant1`, `prof1` et `admin` avec le suffixe `@unicampus.test`. Ne projeter ni `.env` ni l’onglet des jetons. Le script `smoke.sh` crée une délégation et délibère. Pour refaire le geste à la main, choisir une base de démonstration indépendante ou une période sans chevauchement.

## Démonstration de 90 secondes

Tous les chemins ci-dessous partent de [https://localhost:8443/core/](https://localhost:8443/core/). Les résultats sont ceux à vérifier en répétition.

| Temps | Action à l’écran | Ce que Soulafa explique |
|---|---|---|
| 0–15 s | Ouvrir le portail comme `etudiant1`, puis `dossier?etudiantId=1`. | « Keycloak authentifie. Le Gateway reçoit le code OIDC, échange ce code et transmet le jeton. WildFly vérifie à nouveau ce jeton. » |
| 15–30 s | Demander `notes?etudiantId=2&semestreId=1` dans le même profil et montrer le 403. | « Je suis authentifiée. L’identifiant demandé ne correspond pas à celui de mon jeton. Changer l’URL ne change pas mes droits. » |
| 30–50 s | Dans le profil `prof1`, ouvrir `delegations`. Choisir module 1, collègue 502, aujourd’hui, 1 jour. Valider. | « Le titulaire 501 est calculé côté serveur. La fin est inclusive. Le collègue ne peut ni déléguer à son tour ni changer une note délibérée. » |
| 50–72 s | Avec `admin`, ouvrir `administration?resultat=REFUS` puis `administration?action=Administration.deleguer`. Exporter le JSON. | « La trace contient acteur, action, cible, date, IP et résultat. Le refus survit au rollback. L’administrateur peut lire cette trace sans connaître les notes. » |
| 72–90 s | Ouvrir `notes?etudiantId=1&semestreId=1` comme ADMIN, puis le [tableau Grafana](http://localhost:3000/d/unicampus). | « Le serveur refuse même à ADMIN. Ici je surveille le débit, la latence, les erreurs et la profondeur des files JMS. » |

**Si Docker est indisponible**, annoncer la limite. Ouvrir `RM08Test.accesDirectAutreEtudiantRefuseEtTrace`, montrer `never().proceed()` et la vérification de `journal.ajouter`. Exécuter ensuite `DelegationTest` et `GatewayTest`. Ces essais démontrent la logique locale. Ils ne prouvent ni le fonctionnement de Keycloak et WildFly ensemble, ni les privilèges PostgreSQL.

## Cinq questions probables

1. **Pourquoi 401 sur l’API et une redirection sur le portail ?** [Securite](../microservices/gateway/src/main/java/ma/unicampus/gateway/Securite.java) sépare deux chaînes. L’API demande un Bearer et ignore la session web. Le portail démarre le flux OIDC. Un jeton invalide donne 401. Une identité valide hors périmètre donne 403.
2. **Pourquoi ne pas accepter un enseignant fourni dans le formulaire ?** [Authentification](../core/src/main/java/ma/unicampus/core/security/Authentification.java) vérifie signature, expiration, émetteur et audience. [Audit](../core/src/main/java/ma/unicampus/core/security/Audit.java) rejette un enseignant différent et utilise l’identité vérifiée. [Acces.saisie](../core/src/main/java/ma/unicampus/core/security/Acces.java) exige aussi une inscription validée dans le bon module.
3. **Que se passe-t-il le trentième jour ?** [Administration.Delegation.fin](../core/src/main/java/ma/unicampus/core/security/Administration.java) ajoute `jours - 1` à la date de début. Le jour 30 est inclus et le lendemain est refusé. L’horloge du campus utilise Casablanca. Le verrou sur le module sérialise la vérification des chevauchements. [NoteService](../core/src/main/java/ma/unicampus/core/service/NoteService.java) conserve le verrou métier après délibération.
4. **Pourquoi l’audit subsiste-t-il après un refus ?** L’intercepteur exécute sa trace dans `finally`. [Journal.ajouter](../core/src/main/java/ma/unicampus/core/security/Journal.java) s’exécute dans une transaction EJB `REQUIRES_NEW`. [Le SQL](../db/audit.sql) réserve la propriété à un autre compte. Seul ADMIN peut consulter via `lire`. Un appel interdit avant l’intercepteur peut être tracé par `ControleWeb`. Les deux couches peuvent donc laisser deux lignes pour une demande.
5. **Comment diagnostiquer un 500 au lancement ?** Repérer le service et le SHA, puis chercher l’identifiant de corrélation dans les journaux. Sur #46, le premier appel de SERVICE échouait parce que WildFly refusait `Journal.ajouter`. La correction autorise l’écriture interne aux appelants authentifiés. Pour la confirmer il faut rejouer le scénario sur les conteneurs. Un test Mockito n’applique pas les règles EJB du serveur.

## Deux modifications en direct

Faire ces exercices dans une copie de répétition. Garder les seuils du cahier dans la livraison. Revenir aux valeurs initiales par annulation ciblée dans l’éditeur, sans effacer les autres travaux.

### 1. Passer l’affichage de l’audit de 50 à 25 lignes

Dans [SecuriteServletTest](../core/src/test/java/ma/unicampus/core/web/controller/SecuriteServletTest.java), changer `lire(85L, 50, ...)` en `lire(85L, 25, ...)`. Observer l’échec, puis changer `TAILLE_PAGE` dans [SecuriteServlet](../core/src/main/java/ma/unicampus/core/web/controller/SecuriteServlet.java). Vérifier que le curseur renvoie la page suivante et que l’export reste borné à 1 000 lignes.

```powershell
mvn -B -ntp -f core/pom.xml "-Dtest=SecuriteServletTest,JournalTest" test
```

### 2. Simuler une limite de 80 appels par minute

Dans [RequetesTest](../microservices/gateway/src/test/java/ma/unicampus/gateway/RequetesTest.java), attendre 80 succès sur les 150 appels simultanés. Dans [Requetes](../microservices/gateway/src/main/java/ma/unicampus/gateway/Requetes.java), changer `LIMITE` à 80. Expliquer pourquoi un autre utilisateur passe et pourquoi la première place se libère exactement à 60 000 ms. Pour la répétition Docker, aligner aussi la boucle `{1..100}` de `deploy/smoke.sh` sur 80. Rétablir 100 et vérifier que le 101e appel donne 429.

```powershell
mvn -B -ntp -f microservices/pom.xml -pl gateway "-Dtest=RequetesTest,GatewayTest" test
```

## Intégrité du rapport et travail individuel

**Proposition à adapter aux actions réellement effectuées** — « Nous avons utilisé Codex pour analyser les exigences et le dépôt, rechercher des exemples publics, écrire et corriger une partie du code E4, des tests et de la documentation, puis interpréter les journaux. Le tableau de vérification distingue les essais exécutés des contrôles en attente. Les choix de sécurité et les limites qui restent à valider sont explicités dans le rapport. »

Chaque membre doit relire **au moins 30 % des PR des autres membres**. Sur les 26 PR d’autres auteurs observées, cela représente 8 relectures si ce dénominateur est retenu. Recompter avant le rendu, conserver les liens et expliquer un point examiné par PR. Un commentaire automatique, une affectation ou une demande de revue ne prouve pas une relecture personnelle.
