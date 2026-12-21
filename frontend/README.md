# Portail B-School Factory — front

Angular 22, Node 24, TypeScript 6.0, npm (ADR-002, D-050). Connexion par `bsf-auth` en OpenID Connect
(flux « code » + PKCE, client `portail-dev`), avec `angular-oauth2-oidc`. Maquettes et design system :
fichier Figma « Portail B-School Factory — Maquettes ».

## Lancer en local

Prérequis : Node 24 et `bsf-auth` lancé sur `http://localhost:9000` (voir son README).

```bash
npm ci
npm start                 # http://localhost:4200 → renvoie vers la page de connexion de bsf-auth
```

### Configuration : `public/config.json`

L'adresse de `bsf-auth` n'est pas dans le code : le Portail la lit au démarrage dans `config.json` (servi depuis `public/`). **Un même build sert tous les environnements** : au déploiement, seul ce fichier change, sans recompiler.

```json
{ "authIssuer": "http://localhost:9000" }
```

| Clé | Rôle |
|---|---|
| `authIssuer` | Adresse de `bsf-auth`, exactement telle qu'il l'annonce (`issuer`), sans barre finale |

Rien de secret ne va dans ce fichier : comme tout le front, il est lisible par n'importe quel navigateur. Si le fichier est absent ou invalide, ou si `bsf-auth` ne répond pas (arrêté, mauvaise adresse, port du Portail non autorisé par son CORS), le Portail affiche « Service de connexion indisponible » ; le détail est dans la console du navigateur.

Comptes fictifs : ceux de `bsf-auth` (ex. `alice.martin@exemple.test`), avec le mot de passe de `BSF_DEV_PASSWORD`.

## Architecture

```text
src/
├── app/
│   ├── app.ts · app.html · app.scss     coquille : barre produit, bandeau de rôle, contenu, pied de page
│   ├── app.config.ts · app.routes.ts    configuration et routes (écrans chargés à la demande)
│   ├── core/                            ce qui n'existe qu'une fois dans l'application
│   │   ├── auth/                        connexion par bsf-auth : service, garde, configuration, rôles
│   │   ├── config/                      lecture de config.json au démarrage
│   │   └── layout/                      gabarits du design system : product-bar/, role-banner/, footer/
│   ├── features/                        un dossier par fonctionnalité métier
│   │   ├── accueil/                     accueil-page.ts · .html · .scss · .spec.ts
│   │   └── auth/                        callback/ (retour de bsf-auth), indisponible/ (bsf-auth injoignable)
│   └── shared/                          composants, pipes et utilitaires réutilisables (créé au premier besoin)
├── styles.scss                          point d'entrée des styles globaux
└── styles/                              _polices · _jetons (variables du design system) · _base
```

| Dossier | Ce qui y va | Règle |
|---|---|---|
| `core/` | Services uniques (`providedIn: 'root'`), gardes, intercepteurs, gabarits de la coquille | N'importe jamais `features/` |
| `features/<nom>/` | Les écrans d'une fonctionnalité (`<nom>-page`), ses composants, son service d'accès à l'API, ses modèles | N'importe pas une autre fonctionnalité : ce qui est partagé monte dans `shared/` ou `core/` |
| `shared/` | Composants d'affichage, pipes, utilitaires sans état | Ne dépend ni de `core/` ni de `features/` |

Conventions :
- **Un composant = un dossier ou un groupe de fichiers** `nom.ts`, `nom.html`, `nom.scss`, `nom.spec.ts` ; pas de gabarit ni de style dans le `.ts`. `ng generate component` crée directement ce format (SCSS configuré dans `angular.json`).
- **Nommage Angular 20+** : fichier `accueil-page.ts`, classe `AccueilPage`, sans suffixe `.component`.
- **Imports par alias** : `@core/...`, `@features/...`, `@shared/...` (définis dans `tsconfig.json`), plutôt que `../../..`.
- **Routes** : chaque écran est chargé à la demande (`loadComponent`). Une fonctionnalité qui grandit reçoit son fichier `features/<nom>/<nom>.routes.ts`, branché par `loadChildren`.
- **Styles** : les couleurs, polices et ombres viennent des variables CSS de `styles/_jetons.scss` (`var(--couleur-...)`), jamais de valeurs en dur.

## Tests

```bash
npm test                  # tests unitaires (Vitest)
npx playwright install chromium   # une fois
BSF_DEV_PASSWORD=... npm run e2e  # tests de bout en bout (Playwright) — bsf-auth doit tourner
```

PowerShell : `$env:BSF_DEV_PASSWORD="..." ; npm run e2e`.

Les tests de bout en bout démarrent eux-mêmes le Portail (4200) et un **client témoin** `passeport-dev`
(4201, `e2e/client-temoin/`) : une page minimale qui prouve la connexion unique. Ce n'est pas le Passeport
digital, développé par son équipe.

## Choix à connaître

| Sujet | Choix | Pourquoi |
|---|---|---|
| Stockage des jetons | `sessionStorage` | Perdus à la fermeture de l'onglet ; jamais `localStorage` |
| Expiration (5 min aujourd'hui) | La garde relance la connexion à la navigation suivante | Pas de renouvellement silencieux tant qu'ADR-003 n'est pas tranchée ; la session de `bsf-auth` évite de ressaisir le mot de passe |
| Rôles | Lus dans l'`id_token`, **pour l'affichage seulement** | Les droits sont contrôlés par les API, à partir du jeton d'accès (D-043) |
| Polices | Hébergées dans `public/fonts` (licence OFL) | Aucun appel à un service tiers |

**Pas encore là** : déconnexion (ADR-003), menu utilisateur, écrans métier (leurs tickets).
