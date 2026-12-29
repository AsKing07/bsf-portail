# bsf-portail

[![CI](https://github.com/AsKing07/bsf-portail/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/AsKing07/bsf-portail/actions/workflows/ci.yml)

Le Portail B-School Factory suit les projets pédagogiques, du dépôt d'une idée jusqu'à son bilan :

Déposer → Préqualifier → Orienter → Cadrer → Réaliser → Démontrer → Évaluer → Capitaliser.

Un **sujet** est une demande. Il devient un **projet** quand il est cadré.

## Démarrer

Il faut **Docker** allumé, **JDK 25**, **Node 24**, et [`bsf-auth`](https://github.com/AsKing07/bsf-auth) lancé : c'est lui qui gère la connexion.

1. Copier `.env.example` en `.env`, à la racine du dépôt.
2. Y remplir ces trois lignes :

| Variable | Valeur |
|---|---|
| `DB_PASSWORD`, `DB_MIGRATION_PASSWORD` | Au choix, lettres et chiffres seulement |
| `BSF_DEMO_DATA` | `true`, pour avoir des sujets et des projets fictifs |

3. Lancer la base et le back-end :

```bash
docker compose up -d --wait
cd backend
./mvnw spring-boot:run        # Windows : mvnw.cmd spring-boot:run
```

Une page Swagger s'ouvre : elle [liste les routes et permet de les essayer](backend/README.md#essayer-une-route-avec-swagger).

4. Dans un autre terminal, lancer le front :

```bash
cd frontend
npm ci
npm start
```

5. Ouvrir `http://localhost:4200` et se connecter avec un [compte fictif](https://github.com/AsKing07/bsf-auth#comptes-pour-essayer).

## Données fictives

17 sujets, dont 8 devenus des projets : au moins un à chaque statut. Chaque lot a de quoi essayer ses écrans sans attendre les autres.

| Se connecter avec | Ce qu'on trouve |
|---|---|
| Émilie, porteuse | 16 sujets, à tous les statuts |
| Fanny, responsable pédagogique | Des sujets à qualifier et à orienter, et un à elle, sur lequel elle ne peut pas décider |
| David, référent M2I | Un sujet à cadrer, six projets |
| Gabriel, référent MAALSI | Un sujet à cadrer, deux projets |
| Léo, expert | Quatre sujets qu'il soutient |
| Alice, alternante | Un projet en cours, un terminé |

Hugo (M2I) et Karim (MAALSI) n'ont pas de projet en cours : on peut les affecter.

Ces données se créent une seule fois, dans une base sans aucun sujet. Pour repartir de zéro, **en effaçant la base** : `docker compose down -v`, puis `docker compose up -d --wait`.

## Problèmes fréquents

| Ce que l'on voit | Solution |
|---|---|
| « Service de connexion indisponible » | `bsf-auth` n'est pas lancé. L'ouvrir sur `http://localhost:9000`, puis recharger |
| Une erreur dans les écrans, connexion réussie | Le back-end du Portail n'est pas lancé |
| `COMPILATION ERROR` juste après un `git pull` | L'éditeur a laissé des fichiers incomplets. Relancer avec `./mvnw clean spring-boot:run` |
| `release version 25 not supported` | `JAVA_HOME` désigne un ancien JDK. `./mvnw -version` montre lequel |
| PostgreSQL ne répond pas | Allumer Docker, puis `docker compose up -d --wait` |
| PostgreSQL refuse un compte | Un mot de passe a changé dans `.env` après la création de la base. Tout remettre à zéro, **données effacées** : `docker compose down -v`, puis `docker compose up -d --wait` |

## Avant d'ouvrir une pull request

Lancer les commandes de la partie modifiée. La CI refait ces contrôles, et la fusion attend qu'ils passent.

| Dans `backend/`, Docker allumé | Dans `frontend/` |
|---|---|
| `./mvnw spotless:apply` | `npm run format` |
| `./mvnw clean test` | `npm run build` |
| | `npm test -- --watch=false` |

La première ligne met le code en forme toute seule. Côté back-end, un avertissement du compilateur est une erreur.

## Aller plus loin

| Je veux | Où |
|---|---|
| Écrire une route, changer un statut | [backend/README.md](backend/README.md) |
| Écrire un écran | [frontend/README.md](frontend/README.md) |
| Comprendre l'organisation du front | [docs/front.md](docs/front.md) |
| Comprendre la base, ajouter une migration | [docs/base-de-donnees.md](docs/base-de-donnees.md) |
| Savoir pourquoi un choix a été fait | [docs/adr/](docs/adr) |
| Nommer une branche, un commit | [CONTRIBUTING.md](CONTRIBUTING.md) |

Ce dépôt est **public** : aucun secret, aucune donnée réelle.
