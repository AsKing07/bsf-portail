# bsf-portail

Portail B-School Factory : pilotage du cycle de vie des projets pédagogiques, de leur dépôt à leur capitalisation.

> **État : socle.** Le front Angular se connecte par `bsf-auth` (BSF-10). Le back-end ne fait encore qu'une chose : créer et faire évoluer la base de données par des migrations versionnées (BSF-53). Il n'expose pas encore d'API.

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

Prérequis : JDK 25, et l'[environnement local](#environnement-local) démarré.

```bash
cd backend
./mvnw spring-boot:run        # Windows : mvnw.cmd spring-boot:run
```

Le back-end applique les migrations puis s'arrête : c'est normal, il n'a pas encore d'API. Sans les variables, il refuse de démarrer (le message cite alors l'URL ou le compte manquant, par exemple `'url' must start with "jdbc"` quand `DB_URL` est absente).

### Tests du back-end

```bash
cd backend
./mvnw test
```

Les tests appliquent les migrations sur un **vrai PostgreSQL 18** (image `postgres:18.6`, lancée par Testcontainers) et vérifient ce que la base garantit seule : statuts, règles de gestion, historique immuable, droits du compte applicatif. **Docker doit tourner** (ADR-002). Sans Docker, on peut désigner un serveur PostgreSQL 18 existant :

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
