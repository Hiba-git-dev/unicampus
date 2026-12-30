# Contrat d’intégration & UML — Bloc E1 (`core`)

Document de référence pour l’équipe UniCampus (**E2 Fadoua**, **E3 Zakaria**, **E4 Soulafa**) et le rapport technique.

## 1. Diagramme de classes JPA (22 entités + `@Embeddable`)

```mermaid
classDiagram
    class Adresse {
        <<Embeddable>>
        String rue
        String ville
        String codePostal
        String pays
    }

    class Personne {
        <<abstract / JOINED>>
        Long id
        Long version
        String nom
        String prenom
        LocalDate dateNaissance
        String cin
        String email
        String telephone
        Instant dateCreation
        Instant dateModification
    }

    class Etudiant {
        String cne
        boolean boursier
        boolean archive
    }

    class Enseignant {
        String specialite
        String grade
        int volumeHoraireMaxHebdo
    }

    class Etablissement {
        Long id
        String code
        String nom
        Adresse adresse
    }

    class Filiere {
        Long id
        String code
        String nom
    }

    class DossierAcademique {
        Long id
        String parcours
        String promotion
        int creditsEctsValides
    }

    class DiplomeAnterieur {
        Long id
        String intitule
        String etablissementOrigine
        int anneeObtention
        String mention
    }

    class Sanction {
        Long id
        TypeSanction type
        String motif
        LocalDate dateSanction
        LocalDate dateFin
        boolean active
    }

    class EvenementHistorique {
        Long id
        TypeEvenementHistorique type
        String titre
        String description
        Instant dateEvenement
    }

    class PieceJustificative {
        Long id
        TypePieceJustificative type
        String nomOriginal
        String nomStocke
        String typeMime
        long tailleOctets
    }

    class Semestre {
        Long id
        String code
        int numero
        String anneeUniversitaire
        LocalDate dateDebut
        LocalDate dateFin
        LocalDate dateEcheanceInscription
    }

    class Module {
        Long id
        Long version
        String code
        String intitule
        int creditsEcts
        double coefficient
        boolean optionnel
        int capaciteMax
        int placesOccupees
    }

    class Groupe {
        Long id
        String code
        String libelle
        int capacite
    }

    class Salle {
        Long id
        String code
        String nom
        int capacite
        TypeSalle type
    }

    class Seance {
        Long id
        TypeSeance type
        LocalDateTime dateDebut
        LocalDateTime dateFin
    }

    class Absence {
        Long id
        boolean justifiee
        String motif
    }

    class InscriptionPedagogique {
        Long id
        StatutInscription statut
        Instant dateReservation
        Instant dateValidation
        boolean valideAcademiquement
        boolean forceeParResponsable
        String justificationForcage
    }

    class EntreeListeAttente {
        Long id
        StatutListeAttente statut
        Instant dateInscription
        Instant dateProposition
        Instant dateExpiration
    }

    class Examen {
        Long id
        SessionExamen session
        LocalDateTime dateDebut
        LocalDateTime dateFin
    }

    class Note {
        Long id
        SessionExamen session
        double valeur
        boolean validee
    }

    class Deliberation {
        Long id
        double moyenneGenerale
        DecisionDeliberation decision
        Instant dateDeliberation
    }

    class DelegationNote {
        Long id
        LocalDate dateDebut
        LocalDate dateFin
    }

    Personne <|-- Etudiant
    Personne <|-- Enseignant
    Etablissement *-- Adresse
    Etablissement "1" --> "*" Filiere
    Etablissement "1" --> "*" Salle
    Filiere "1" --> "*" Etudiant
    Filiere "1" --> "*" Semestre
    Etudiant "1" -- "1" DossierAcademique
    DossierAcademique "1" --> "*" DiplomeAnterieur
    DossierAcademique "1" --> "*" Sanction
    DossierAcademique "1" --> "*" PieceJustificative
    Etudiant "1" --> "*" EvenementHistorique
    Semestre "1" --> "*" Module
    Semestre "1" --> "*" Groupe
    Enseignant "0..1" --> "*" Module : responsable
    Module "*" --> "*" Module : prerequis
    Module "1" --> "*" Seance
    Enseignant "1" --> "*" Seance
    Groupe "1" --> "*" Seance
    Salle "1" --> "*" Seance
    Etudiant "1" --> "*" Absence
    Seance "1" --> "*" Absence
    Etudiant "1" --> "*" InscriptionPedagogique
    Module "1" --> "*" InscriptionPedagogique
    Etudiant "1" --> "*" EntreeListeAttente
    Module "1" --> "*" EntreeListeAttente
    Module "1" --> "*" Examen
    Salle "1" --> "*" Examen
    Enseignant "1" --> "*" Examen : surveillant
    Etudiant "1" --> "*" Note
    Module "1" --> "*" Note
    Etudiant "1" --> "*" Deliberation
    Semestre "1" --> "*" Deliberation
    Module "1" --> "*" DelegationNote
    Enseignant "1" --> "*" DelegationNote : delegant/delegue
```

## 2. Diagramme de séquence — RM-01 (Liste d’attente & expiration 48 h / 24 h)

```mermaid
sequenceDiagram
    participant Timer as RappelScheduler (@Schedule)
    participant Svc as InscriptionService (JTA)
    participant DB as PostgreSQL (core)
    participant JMS as EvenementMetierPublisher
    participant Topic as UniCampusEvents (Artemis)

    Timer->>Svc: executerExpirationsRM01() [toutes les 5 min]
    Svc->>DB: FIND_RESERVATIONS_EXPIREES (> 48 h, optionnel, RESERVEE)
    DB-->>Svc: InscriptionPedagogique expirées
    loop Pour chaque réservation expirée
        Svc->>DB: statut = LIBEREE, module.placesOccupees - 1
        Svc->>DB: FIND_PREMIER_EN_ATTENTE (FIFO)
        alt Étudiant trouvé en attente
            Svc->>DB: statut = PROPOSEE, expiration = maintenant + 24 h
            Svc->>JMS: publier("PLACE_PROPOSEE", payload) [REQUIRES_NEW]
            JMS->>Topic: Message PERSISTENT (eventType=PLACE_PROPOSEE)
        end
    end
    Svc->>DB: FIND_PROPOSITIONS_EXPIREES (> 24 h, PROPOSEE)
    loop Pour chaque proposition expirée
        Svc->>DB: statut = EXPIREE
        Svc->>DB: Proposer au suivant en attente (+24 h) + JMS PLACE_PROPOSEE
    end
```

## 3. Contrat REST (`/api/v1`) — pour E2 (Fadoua) & E4 (Soulafa)

| Domaine | Méthode | Route | Description |
|---|---|---|---|
| **F-01 / F-05** | `GET` | `/api/v1/etudiants` | Recherche paginée Criteria API (`nom`, `cne`, `filiereId`, `promotion`, `statut`, `page`, `size`) |
| **F-01** | `GET` | `/api/v1/etudiants/{id}` | Consulter un étudiant |
| **F-01** | `POST` | `/api/v1/etudiants` | Créer un étudiant (`201 Created`) |
| **F-01** | `PUT` | `/api/v1/etudiants/{id}` | Modifier un étudiant actif |
| **F-01** | `PUT` | `/api/v1/etudiants/{id}/archiver` | Archiver sans suppression |
| **F-02** | `GET / PUT` | `/api/v1/etudiants/{id}/dossier` | Consulter / créer ou modifier le dossier académique |
| **F-02** | `GET / POST / DELETE` | `/api/v1/etudiants/{id}/dossier/diplomes[/{diplomeId}]` | Gérer les diplômes antérieurs |
| **F-02** | `GET / POST / PUT` | `/api/v1/etudiants/{id}/dossier/sanctions[/{sanctionId}/desactiver]` | Gérer les sanctions |
| **F-03** | `GET / POST` | `/api/v1/etudiants/{id}/historique` | Historique chronologique (`?type=INSCRIPTION\|NOTE\|ABSENCE\|STAGE`) |
| **F-04** | `GET / POST / DELETE` | `/api/v1/etudiants/{id}/pieces[/{pieceId}]` | Dépôt sécurisé PDF/JPG/PNG ≤ 10 Mo (**S-15**) |
| **F-04** | `GET` | `/api/v1/etudiants/{id}/pieces/{pieceId}/telecharger` | Téléchargement binaire |
| **F-06** | `POST / GET` | `/api/v1/catalogue/{etablissements,semestres,modules,groupes,salles}` | Catalogue académique |
| **F-08** | `POST / GET` | `/api/v1/planning/seances`, `/api/v1/planning/groupes/{id}/seances` | Planification sans conflit + plafond 24 h (**RM-06**) |
| **F-07 / F-09** | `POST / PUT / GET` | `/api/v1/inscriptions`, `/{id}/valider`, `/etudiants/{id}`, `/liste-attente` | Inscriptions pédagogiques (**RM-01/02/06/07**) |
| **F-11** | `POST / GET` | `/api/v1/examens`, `/api/v1/examens/modules/{id}` | Planification des examens |
| **F-12** | `POST / GET` | `/api/v1/notes`, `/api/v1/notes/etudiants/{e}/semestres/{s}` | Saisie des notes (**RM-02, RM-06**) |
| **F-13** | `POST` | `/api/v1/deliberations/etudiants/{e}/semestres/{s}` | Délibération, moyennes & compensation |
| **F-14** | `GET` | `/api/v1/documents/etudiants/{e}/attestation` | Attestation PDF |
| **F-14** | `GET` | `/api/v1/documents/etudiants/{e}/semestres/{s}/releve` | Relevé de notes PDF |

## 4. Contrat JMS — pour E3 (Zakaria)

- **Destination JNDI** : `java:/jms/topic/UniCampusEvents` (`Topic`, `DeliveryMode.PERSISTENT`)
- **Propriété de filtrage** : `eventType` (String)
- **Événements émis** :
  - `PREREQUIS_FORCE` : `{"etudiantId":...,"moduleId":...,"enseignantId":...,"justification":"..."}`
  - `INSCRIPTION_VALIDEE` : `{"inscriptionId":...,"etudiantId":...,"moduleId":...}`
  - `PLACE_PROPOSEE` : `{"entreeId":...,"etudiantId":...,"moduleId":...,"expiration":"..."}`
  - `RAPPEL_INSCRIPTION` : `{"semestreId":...,"code":"...","echeance":"..."}`
  - `EXAMEN_PLANIFIE` : `{"examenId":...,"moduleId":...,"session":"...","dateDebut":"..."}`
  - `NOTES_PUBLIEES` : `{"etudiantId":...,"semestreId":...,"moyenne":...,"decision":"..."}`

## 5. Points d’intégration E2 / E4
- **E2 (Servlets)** : injecter `@EJB PieceJustificativeService` pour l’upload multipart et `@EJB InscriptionWizardBean` (`@Stateful`) pour le parcours multi-étapes.
- **E4 (Sécurité & DevOps)** :
  - Datasource attendue dans WildFly : `java:jboss/datasources/UniCampusDS`
  - Répertoire d’upload hors racine web : variable d’env `UNICAMPUS_UPLOAD_DIR` (ou propriété `unicampus.upload.dir`)
  - Rôles à appliquer via `@DeclareRoles` / `@RolesAllowed` + intercepteur d’audit **RM-08** sur les EJB de `ma.unicampus.core.service`.
