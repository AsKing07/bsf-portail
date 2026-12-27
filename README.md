# bsf-portail

Portail B-School Factory : pilotage du cycle de vie des projets pédagogiques, de leur dépôt à leur capitalisation.

> **État : socle.** Le front Angular se connecte par `bsf-auth` (BSF-10). Le back-end applique ses migrations (BSF-53), vérifie les jetons et expose une première route, qui sert de modèle aux suivantes (BSF-99). Les sujets, les projets et leurs changements de statut sont prêts à l'emploi, avec des données fictives (BSF-102). Les stories du parcours métier restent à écrire.

## Parcours métier couvert

Déposer → Préqualifier → Orienter → Cadrer → Réaliser → Démontrer → Évaluer → Capitaliser.

Un *sujet* est une demande pas encore acceptée ; il devient un *projet* lorsqu'il est accepté et cadré.

## Contenu du dépôt

| Dossier | Contenu |
|---|---|
| `frontend/` | Application Angular |
| `backend/` | API Spring Boot |
| `docs/` | Documentation technique, décisions d'architecture (ADR) |
| `compose.yaml`, `docker/` | Environnement local : PostgreSQL (BSF-52) |
| `.github/` | Modèle de pull request |

## Stack

Fixée par l'[ADR-002](docs/adr/ADR-002-stack-technique.md) : Angular 22 (front), Spring Boot 4.1 et Java 25 (back), PostgreSQL 18 (base), Maven avec Maven Wrapper. Migrations de base : **Flyway** (BSF-53, voir plus bas).

## Base de données

### Ce qui est en place (BSF-53)

Le schéma est créé et modifié **uniquement par des migrations Flyway**, dans [`backend/src/main/resources/db/migration`](backend/src/main/resources/db/migration). Au démarrage, le back-end les applique dans l'ordre sur une base vide ou en retard ; il ne refait jamais une migration déjà appliquée.

| Migration | Contenu |
|---|---|
| `V1__create_portail_schema.sql` | Les 12 tables du modèle figé (D-051), avec clés, unicités, clés étrangères et contraintes `CHECK` : statuts, règles de gestion RG-02, RG-03, RG-06, RG-13, RG-15, RG-16, RG-18, RG-24 |
| `V2__load_programs.sql` | Les deux formations, `M2I` et `MAALSI`. **Aucun compte** |
| `V3__protect_history.sql` | Décisions et commentaires **immuables** (triggers), mise à jour automatique de `updated_at` |
| `V4__grant_application_role.sql` | Droits du compte applicatif : lire, insérer, mettre à jour ; **jamais supprimer** |
| `V5__add_subject_entity.sql` | Entité **obligatoire** d'un sujet, lue par le filtre du portefeuille (BSF-97) |

Le contenu de chaque colonne suit le dictionnaire de données du projet ; les noms physiques sont en anglais (D-072), les codes de statut en français (D-074).

**Trois règles à respecter :**
1. **Une migration fusionnée dans `main` ne se modifie jamais.** Une correction passe par une nouvelle migration (`V6__…`). Flyway compare une somme de contrôle de chaque fichier et refuse de démarrer si une migration appliquée a changé.
2. **Ajouter un statut**, c'est une migration **et** une constante dans l'`enum` Java correspondant (`fr.bsf.portail.domain`), dans la même pull request : un test vérifie qu'ils sont identiques.
3. **Aucun compte, aucune donnée réelle dans une migration** (D-038, D-045). Les dépôts sont publics.

### Pourquoi Flyway

| | Flyway (retenu) | Liquibase |
|---|---|---|
| Format | **SQL pur**, lisible par toute l'équipe | Changelogs YAML ou XML, traduits en SQL |
| Ce que notre schéma demande | Contraintes `CHECK`, index uniques partiels, triggers : du SQL PostgreSQL, écrit tel quel | Les mêmes éléments finiraient en blocs SQL bruts dans le changelog |
| Retour arrière | Pas automatique en version libre : on corrige par une nouvelle migration | Déclaratif |
| Intégration | Lancé par Spring Boot au démarrage (`spring-boot-starter-flyway`) | Idem |
| PostgreSQL 18 | Version vérifiée par l'éditeur ; testée ici sur PostgreSQL 18.6 | — |

Le retour arrière automatique n'apporte rien à notre règle : une migration fusionnée ne se modifie pas, on avance toujours. Choix fait par le PO le 23/12/2026 (BSF-53).

### Deux comptes PostgreSQL

| Variable | Compte | Droits |
|---|---|---|
| `DB_MIGRATION_USER` / `DB_MIGRATION_PASSWORD` | **Migration** : propriétaire des tables, utilisé par Flyway seulement | Tous, sur le schéma |
| `DB_USER` / `DB_PASSWORD` | **Applicatif** : celui du back-end | `SELECT`, `INSERT`, `UPDATE`. **Aucun `DELETE`**, aucune modification du schéma, lecture seule sur les formations, ajout seul dans l'historique |

C'est la règle « on ne supprime jamais » (RG-12, RG-19) appliquée par la base elle-même : même un bug ou une injection SQL dans le back-end ne peut rien effacer. Le compte applicatif est créé **hors des migrations**, parce qu'il a un mot de passe : en local par l'[environnement Docker](#environnement-local) (BSF-52), en hébergement par l'ADR-006.

## Lancer le projet

### Environnement local

`compose.yaml` démarre PostgreSQL, dans les versions du projet. Seul prérequis : **Docker**.

1. Copier `.env.example` en `.env` à la racine du dépôt (`cp .env.example .env`, ou `Copy-Item .env.example .env` sous PowerShell).
2. Y renseigner `DB_PASSWORD` et `DB_MIGRATION_PASSWORD` : deux mots de passe au choix, **lettres et chiffres uniquement**.
3. Démarrer :

```bash
docker compose up -d --wait     # rend la main quand la base est vraiment prête
```

| Service | Adresse sur le poste | Contenu |
|---|---|---|
| PostgreSQL 18.6 | `localhost:5434` | Base `bsf_portail`, avec ses deux comptes, sans aucune table : c'est Flyway qui les crée |

Rien n'est joignable depuis le réseau : les ports sont publiés sur `127.0.0.1` seulement. Chaque dépôt a son propre environnement et son port (`bsf-auth` : 5433, `bsf-portail` : 5434), différents du 5432 habituel : ils tournent côte à côte, même avec un PostgreSQL déjà installé sur le poste.

| Besoin | Commande |
|---|---|
| Voir l'état | `docker compose ps` |
| Lire les journaux de la base | `docker compose logs db` |
| Ouvrir une console SQL | `docker compose exec db psql -U postgres bsf_portail` |
| Arrêter, **en gardant les données** | `docker compose down` |
| ⚠️ Tout remettre à zéro, **données effacées** | `docker compose down -v`, puis `docker compose up -d --wait` |

**À savoir** : la base et ses comptes ne sont créés qu'au **tout premier** démarrage. Changer ensuite un nom ou un mot de passe dans `.env` n'a aucun effet sur une base existante : il faut une remise à zéro. Même chose si ce premier démarrage a échoué.

Les mails de développement sont captés par le collecteur de `bsf-auth`, seul service qui en enverra au MVP.

### Back-end

Prérequis : JDK 25, et l'[environnement local](#environnement-local) démarré. Dans `.env`, `AUTH_ISSUER_URL` doit valoir `http://localhost:9000` : c'est la valeur du modèle, à ajouter si votre `.env` est plus ancien.

```bash
cd backend
./mvnw spring-boot:run        # http://127.0.0.1:9001 (Windows : mvnw.cmd spring-boot:run)
```

Au démarrage, le back-end applique les migrations, vérifie que les entités Java correspondent aux tables, puis attend les appels. S'il manque une variable, il refuse de démarrer.

Une adresse ouverte dans le navigateur répond **401** : c'est normal, chaque appel doit porter un jeton de `bsf-auth`. Il faut donc aussi lancer [`bsf-auth`](https://github.com/AsKing07/bsf-auth) pour appeler l'API ; l'ordre de démarrage est libre.

### Données fictives

Pour développer sans attendre les autres : ajouter `BSF_DEMO_DATA=true` dans `.env`, puis relancer le back-end. Il crée 17 sujets, dont 8 devenus des projets : **au moins un à chaque statut**.

| Personne | Rôle | Peut se connecter | Ce qu'on trouve |
|---|---|---|---|
| Fanny Moreau | Responsable pédagogique, porteuse | Oui | Un sujet à elle, sur lequel elle ne peut pas décider ; ceux des autres dans sa file |
| David Leroy | Référent M2I | Oui | Un sujet à cadrer ; six projets, un par statut |
| Alice Martin | Alternante M2I | Oui | Un projet en cours, un terminé |
| Hugo Nguyen | Alternant M2I | Oui | Trois anciens projets, **aucun en cours** : on peut l'affecter |
| Émilie Robert | Porteuse | Non, pas encore | Presque tous les sujets |
| Gabriel Simon | Référent MAALSI | Non, pas encore | Un sujet à cadrer, deux projets |
| Léo Garnier | Expert | Non, pas encore | Sponsor de quatre sujets |

- Elles ne sont créées que dans une base **sans aucun sujet**. Pour repartir de zéro : `docker compose down -v`, puis `docker compose up -d --wait`. ⚠️ Cela efface la base.
- Variable vide ou absente : rien n'est créé. À n'activer que sur son poste.

### Ajouter une route

Le dossier `program/` est le modèle : `GET /api/v1/programs` renvoie les formations. **Un dossier par sujet métier**, avec les mêmes cinq rôles :

| Fichier | Son rôle |
|---|---|
| `Program` | **Entité** JPA : l'image Java de la table |
| `ProgramRepository` | **Requêtes**. Étend `Repository`, jamais `JpaRepository` : aucune méthode de suppression |
| `ProgramService` | **Règles et transactions**. C'est ici que se vérifie le lien avec l'objet : son sujet, son équipe, sa formation |
| `ProgramResponse` | **Ce que l'API renvoie**, jamais l'entité elle-même |
| `ProgramController` | **Adresse et rôle demandé**, rien de plus |

1. La table manque ? Écrire d'abord une migration (voir [les trois règles](#base-de-données)). Hibernate ne modifie jamais le schéma.
2. Copier le dossier `program/` et l'adapter.
3. Dire qui peut appeler la route avec `@PreAuthorize`. **Un test échoue si on l'oublie.**
4. Écrire les tests : le cas normal, un appel sans le bon rôle (403), un objet introuvable (404).

| Besoin | Comment |
|---|---|
| Réserver une route à un rôle | `@PreAuthorize("hasRole('PORTEUR')")`, ou `hasAnyRole('REFERENT_M2I', 'REFERENT_MAALSI')` |
| Savoir qui appelle | Paramètre `@AuthenticationPrincipal CurrentUser user` : `user.id()` est l'UUID à enregistrer |
| Refuser selon une règle | `throw ApiException.forbidden("…")` ou `ApiException.notFound("…")`, depuis le service |
| Contrôler les champs reçus | `@Valid` sur le corps, puis `@NotBlank(message = "obligatoire")`, `@Size`… sur les champs |
| Écrire en base | `@Transactional` sur la méthode du service |
| Refuser un champ après une vérification | `throw ApiException.invalidField("sponsorId", "compte inconnu")` : le front l'affiche sous le champ |
| Refuser à cause de l'état actuel | `throw ApiException.conflict("CODE", "…")` (409) |
| Afficher le nom d'une personne | `UserDirectory.names(ids)`, un seul appel pour toute une liste. En base, on n'enregistre que l'identifiant |
| Connaître l'heure | `clock.instant()`, avec `Clock` reçu dans le constructeur |

**Erreurs** : toutes ont la forme `{ timestamp, status, code, message, path }`, plus `fields` si des champs sont en cause : `[{ "name": "title", "message": "obligatoire" }]`. Une route n'en construit jamais elle-même.

⚠️ Dans un corps de requête, écrire `Integer` et non `int`, `Boolean` et non `boolean`. Un `int` absent rend toute la requête illisible, sans dire quel champ manque.

### Sujets, projets et changements de statut

Le dossier `domain/` est **commun à toute l'équipe** : `Subject`, `Project`, `Milestone`, `TeamMember` et `Decision` y sont déjà. Chacun écrit ses routes, ses règles et ses listes dans **son propre dossier**, par exemple `qualification/`, et se sert de `domain/`. Une liste propre à un écran s'écrit dans un `Repository` à soi, sur la même entité.

**Un statut ne se change que par `StatusEngine`.** Il vérifie que le changement existe, que la personne en a le droit et que le motif est là. Puis il écrit le statut et l'historique ensemble.

| Besoin | Appel |
|---|---|
| Déposer un sujet | `engine.deposit(content, sponsorId, entityCode, user)` |
| Demander un complément, préqualifier, ajourner, refuser, resoumettre | `engine.change(subject, SubjectStatus.…, reason, user)` |
| Orienter | `engine.orient(subject, programCode, reason, user)` |
| Cadrer : le sujet devient un projet | `engine.frame(subject, objectives, milestones, user)` |
| Faire avancer un projet. Le clôturer libère son équipe | `engine.change(project, ProjectStatus.…, reason, user)` |
| Savoir quels boutons afficher | `engine.possible(subject, user)`, à renvoyer au front |

Qui a le droit de faire quoi se lit dans `domain/Transition.java`, une ligne par changement (D-048, D-054). Le porteur d'un sujet ne décide jamais dessus, même s'il est responsable pédagogique (D-053).

Exemple : la route qui rend une décision sur un sujet.

```java
record DecisionRequest(
        @NotNull(message = "obligatoire") SubjectStatus status,
        @Size(max = 2000, message = "2 000 caractères au plus") String reason) {}

// Contrôleur
@PostMapping("/api/v1/subjects/{id}/decisions")
@PreAuthorize("hasRole('RESPONSABLE_PEDAGOGIQUE')")
void decide(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request, @AuthenticationPrincipal CurrentUser user) {
    qualification.decide(id, request, user);
}

// Service
@Transactional
void decide(UUID id, DecisionRequest request, CurrentUser user) {
    Subject subject = subjects.findById(id).orElseThrow(() -> ApiException.notFound("Ce sujet n'existe pas."));
    engine.change(subject, request.status(), request.reason(), user);
}
```

Rien d'autre à écrire : les refus deviennent des réponses 400, 403 ou 409 au bon format.

**Ce que `StatusEngine` ne vérifie pas**, et qui reste à écrire dans chaque story : qui a le droit de **lire** un sujet ou un projet, la longueur des champs, que le sponsor et l'entité existent, et les règles d'équipe (5 membres au plus, un seul projet à la fois).

**Annuaire** : `UserDirectory` donne le nom et les rôles d'un compte. Pour l'instant, `FakeUserDirectory` répond avec des personnes fictives. BSF-70 le remplacera par un appel à `bsf-auth`, sans changer le code qui l'utilise.

**Deux pièges de JPA dans ce projet** :
- Pas de `cascade = REMOVE` ni d'`orphanRemoval` : ils déclenchent des `DELETE`, que le compte applicatif n'a pas le droit de faire.
- `updated_at` est rempli par la base (trigger) : l'annoter `@Generated(event = EventType.UPDATE)` et ne jamais l'écrire.

### Tests du back-end

```bash
cd backend
./mvnw test
```

Tous les tests tournent sur un **vrai PostgreSQL 18** (image `postgres:18.6`, lancée par Testcontainers). `PortailMigrationsTest` vérifie ce que la base garantit seule : statuts, règles de gestion, historique immuable, droits du compte applicatif. `ApiTest` démarre l'application et l'appelle en HTTP, avec des jetons signés par un faux `bsf-auth`. `StatusEngineTest` essaie toutes les combinaisons de statuts et de profils. **Docker doit tourner** (ADR-002). Sans Docker, on peut désigner un serveur PostgreSQL 18 existant :

```bash
BSF_TEST_POSTGRES_URL="jdbc:postgresql://localhost:5432/postgres?user=postgres&password=..." ./mvnw test
```

Les tests y créent leurs propres bases et comptes, jetables, puis les suppriment ; ils ne touchent à aucune base existante.

### Front-end

Voir [`frontend/README.md`](frontend/README.md).

## Dépendances avec les autres dépôts

- `bsf-auth` : identité, comptes et rôles, partagés avec les autres produits du programme.
- `bsf-contracts` : contrats d'API (OpenAPI) échangés avec les autres groupes. Le Portail **consomme** ces services, il ne les réimplémente pas.

## Données

Toutes les données de développement, de test et de démonstration sont **fictives**.

## Contribuer

Voir [CONTRIBUTING.md](CONTRIBUTING.md) : branches courtes, commits référençant le ticket Jira `BSF-xx`, pull requests vers `main`.

## Maintenance

Squad Portail. Le suivi du travail se fait dans le projet Jira `BSF`.
