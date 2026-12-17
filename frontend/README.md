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

Comptes fictifs : ceux de `bsf-auth` (ex. `alice.martin@exemple.test`), avec le mot de passe de `BSF_DEV_PASSWORD`.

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
