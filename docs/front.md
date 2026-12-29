# Le front en détail

Pour écrire un écran, le [README du front](../frontend/README.md) suffit. Cette page explique le reste.

## Organisation

```text
src/
├── app/
│   ├── app.ts · app.html · app.scss     coquille : barre produit, bandeau de rôle, menu, contenu, pied de page
│   ├── app.config.ts · app.routes.ts    configuration et routes
│   ├── core/                            ce qui n'existe qu'une fois dans l'application
│   │   ├── api/                         appels à l'API : adresse, erreurs, attente
│   │   ├── auth/                        connexion par bsf-auth : service, gardes, rôles
│   │   ├── config/                      lecture de config.json au démarrage
│   │   └── layout/                      product-bar/, role-banner/, side-nav/ (menu), footer/, titre d'onglet
│   ├── features/                        un dossier par fonctionnalité métier, avec son fichier de routes
│   │   ├── accueil/ · auth/ · acces-refuse/
│   │   ├── catalogue/                   page modèle, à lire et à copier
│   │   └── sujets/ · qualification/ · projets/ · comptes/ · equipe/
│   └── shared/                          composants réutilisables, listés dans le README du front
├── styles.scss                          point d'entrée des styles globaux
└── styles/                              _polices · _jetons (design system) · _base · _composants (boutons, champs, tableaux, cartes)
```

Une règle simple : `core/` n'importe jamais `features/`, et `shared/` ne dépend ni de l'un ni de l'autre.

**Conventions**

- **Un composant = un dossier ou un groupe de fichiers** `nom.ts`, `nom.html`, `nom.scss`, `nom.spec.ts` ; pas de gabarit ni de style dans le `.ts`. `ng generate component` crée directement ce format (SCSS configuré dans `angular.json`).
- **Nommage Angular 20+** : fichier `accueil-page.ts`, classe `AccueilPage`, sans suffixe `.component`.
- **Imports par alias** : `@core/...`, `@features/...`, `@shared/...` (définis dans `tsconfig.json`), plutôt que `../../..`.
- **Routes** : chaque écran est chargé à la demande (`loadComponent`). Chaque fonctionnalité a son fichier `features/<nom>/<nom>.routes.ts` : chacun travaille dans le sien, sans toucher à celui des autres.
- **Styles** : les couleurs, polices et ombres viennent des variables CSS de `styles/_jetons.scss` (`var(--couleur-...)`), jamais de valeurs en dur.

## Configuration : `public/config.json`

Les adresses de `bsf-auth` et de l'API ne sont pas dans le code : le Portail les lit au démarrage dans `config.json` (servi depuis `public/`). **Un même build sert tous les environnements** : au déploiement, seul ce fichier change, sans recompiler.

```json
{
  "authIssuer": "http://localhost:9000",
  "portailApi": "http://localhost:9001"
}
```

| Clé | Rôle |
|---|---|
| `authIssuer` | Adresse de `bsf-auth`, exactement telle qu'il l'annonce (`issuer`), sans barre finale |
| `portailApi` | Adresse du back-end du Portail, sans barre finale |

Rien de secret ne va dans ce fichier : comme tout le front, il est lisible par n'importe quel navigateur. Si le fichier est absent ou invalide, ou si `bsf-auth` ne répond pas (arrêté, mauvaise adresse, port du Portail non autorisé par son CORS), le Portail affiche « Service de connexion indisponible » ; le détail est dans la console du navigateur.

## Tests de bout en bout

Ils pilotent un vrai navigateur. `bsf-auth` doit tourner.

```bash
npx playwright install chromium   # une seule fois
BSF_DEV_PASSWORD=... npm run e2e  # PowerShell : $env:BSF_DEV_PASSWORD="..." ; npm run e2e
```

Ils démarrent eux-mêmes le Portail (4200) et un **client témoin** (4201, `e2e/client-temoin/`) : une page minimale qui prouve la connexion unique. Ce n'est pas le Passeport digital, développé par son équipe.

## Choix à connaître

| Sujet | Choix | Pourquoi |
|---|---|---|
| Connexion | OpenID Connect, flux « code » et PKCE, avec `angular-oauth2-oidc` | Le même compte sert aux trois produits |
| Stockage des jetons | `sessionStorage`, jamais `localStorage` | Perdus à la fermeture de l'onglet |
| Session | Jeton de 30 minutes, renouvelé avant une saisie (ADR-003) | Une saisie n'est pas interrompue |
| Rôles | Lus dans l'`id_token`, **pour l'affichage seulement** | Les droits sont contrôlés par les API, à partir du jeton d'accès (D-043) |
| Polices | Hébergées dans `public/fonts` (licence OFL) | Aucun appel à un service tiers |

**Pas encore là** : la déconnexion et le menu utilisateur (BSF-84), les écrans métier (leurs tickets).

Maquettes : fichier Figma « Portail B-School Factory — Maquettes ».
