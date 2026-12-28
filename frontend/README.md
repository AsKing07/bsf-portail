# Portail B-School Factory — front

Angular 22, Node 24, TypeScript 6.0, npm (ADR-002, D-050). Connexion par `bsf-auth` en OpenID Connect
(flux « code » + PKCE, client `portail-dev`), avec `angular-oauth2-oidc`. Maquettes et design system :
fichier Figma « Portail B-School Factory — Maquettes ».

## Lancer en local

Prérequis : Node 24, `bsf-auth` lancé sur `http://localhost:9000` (voir son README) et le back-end du Portail lancé sur `http://localhost:9001` (voir le [README principal](../README.md)). Sans le back-end, le Portail s'ouvre, mais les écrans qui lisent des données affichent une erreur.

```bash
npm ci
npm start                 # http://localhost:4200 → renvoie vers la page de connexion de bsf-auth
```

**Première visite : ouvrir `http://localhost:4200/catalogue`.** Cette page montre tous les composants communs, une lecture et un envoi de données. Elle n'existe qu'en développement.

### Configuration : `public/config.json`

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

Comptes fictifs : ceux de `bsf-auth` (ex. `alice.martin@exemple.test`), avec le mot de passe de `BSF_DEV_PASSWORD`.

## Architecture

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
│   └── shared/                          composants réutilisables (liste plus bas)
├── styles.scss                          point d'entrée des styles globaux
└── styles/                              _polices · _jetons (design system) · _base · _composants (boutons, champs, tableaux, cartes)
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
- **Routes** : chaque écran est chargé à la demande (`loadComponent`). Chaque fonctionnalité a son fichier `features/<nom>/<nom>.routes.ts` : chacun travaille dans le sien, sans toucher à celui des autres.
- **Styles** : les couleurs, polices et ombres viennent des variables CSS de `styles/_jetons.scss` (`var(--couleur-...)`), jamais de valeurs en dur.

## Ajouter une page

Les pages du sprint 6 existent déjà : elles affichent « Écran à venir ». Il suffit de remplacer ce contenu.

1. **Créer l'écran** : `npx ng generate component features/sujets/mes-sujets-page`.
2. **Le brancher** : dans `features/sujets/sujets.routes.ts`, remplacer `AConstruirePage` par le nouvel écran et retirer `data`.
3. **Vérifier l'accès** : la route porte `roleGuard('PORTEUR')`. Si l'accès dépend d'un lien avec l'objet (« mon » projet), pas de garde : l'API répond 403 et l'écran l'affiche.
4. **Écran de saisie** : ajouter `freshSessionGuard` après `roleGuard`. La session est renouvelée avant la saisie, pas pendant.
5. **Nouvelle entrée de menu** : l'ajouter dans `core/layout/side-nav/navigation.ts`, après la route. Un test échoue si la route manque.

Cacher un bouton ou une page n'est pas une protection : **le back-end contrôle chaque droit**.

### Lire des données

```ts
protected readonly subjects = httpResource<Subject[]>(() => '/api/v1/subjects');
```

```html
@if (subjects.hasValue()) {
  <!-- le contenu, avec subjects.value() -->
} @else {
  <app-resource-state [resource]="subjects" />
}
```

- L'adresse commence par `/api/` : celle du back-end et le jeton sont ajoutés tout seuls.
- `app-resource-state` affiche l'attente, l'accès refusé, l'élément introuvable, la session expirée ou la panne.
- Lire `value()` sans vérifier `hasValue()` provoque une erreur si l'appel a échoué.

### Envoyer des données

Copier `submit()` dans `features/catalogue/catalogue-page.ts` : il affiche les erreurs de saisie, bloque le double envoi, et montre le refus du serveur sans perdre la saisie.

- `readyToSend(form)` fait apparaître les erreurs de saisie et dit si l'envoi est possible.
- `showRefusal(form, toApiFailure(error))` place chaque refus du serveur sous son champ, et donne le message à afficher en haut du formulaire.
- **Donner aux champs du formulaire le même nom que dans la requête** (`title`, `skills.0.level`…) : c'est ainsi que le refus trouve sa place. Un refus sans champ correspondant s'affiche en haut.

### Composants communs

| Besoin | À utiliser | Où |
|---|---|---|
| Champ avec libellé, aide et erreur | `<app-field>` et l'attribut `appFieldControl` sur le champ | `shared/field` |
| Règles de saisie | `notBlank`, `httpsUrl` | `shared/field/field-errors.ts` |
| Statut d'un sujet, d'un projet, d'un livrable | `<app-status-badge>` | `shared/status-badge` |
| Message d'information, de succès, d'erreur | `<app-message>` | `shared/message` |
| Écran vide, sans résultat | `<app-screen-state>` | `shared/screen-state` |
| Étapes d'un formulaire | `<app-steps>` | `shared/steps` |
| Pages d'une liste | `<app-pagination>` | `shared/pagination` |
| Colonne triable | `<th appSortHeader>` | `shared/sort-header` |
| Fil d'Ariane | `<app-breadcrumb>` | `shared/breadcrumb` |
| Boutons, cartes, tableaux, mise en page | Classes `bouton`, `carte`, `tableau`, `page`, `pile`, `rangee`, `actions` | `styles/_composants.scss` |

Un composant manque ? S'il ne sert qu'à un écran, il va dans le dossier de cet écran. S'il sert à deux personnes, prévenir le groupe avant de l'ajouter à `shared/`.

## Tests

```bash
npm test                  # tests unitaires (Vitest)
npm run format            # mise en forme, avant chaque commit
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
| Session | Jeton de 30 min visé, renouvelé avant une saisie (ADR-003) | Une saisie n'est pas interrompue. Aujourd'hui `bsf-auth` donne encore 5 min : le réglage viendra avec BSF-84 |
| Rôles | Lus dans l'`id_token`, **pour l'affichage seulement** | Les droits sont contrôlés par les API, à partir du jeton d'accès (D-043) |
| Polices | Hébergées dans `public/fonts` (licence OFL) | Aucun appel à un service tiers |

**Pas encore là** : déconnexion et menu utilisateur (décidés dans l'ADR-003, à réaliser), écrans métier (leurs tickets).
