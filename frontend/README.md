# Front du Portail

Angular 22, TypeScript 6, Node 24. Pour le lancer : [README principal](../README.md#démarrer).

**Première visite : ouvrir `http://localhost:4200/catalogue`.** Cette page montre tous les composants communs, une lecture et un envoi de données. Elle n'existe qu'en développement. Son code se copie.

## Où écrire son code

| Dossier | Contenu | Règle |
|---|---|---|
| `features/<nom>/` | **Le vôtre** : un dossier par fonctionnalité, avec ses écrans et ses routes | N'utilise pas le dossier d'une autre fonctionnalité |
| `shared/` | **Commun à tous** : champs, badges, messages, pagination | Prévenir le groupe avant d'y ajouter un composant |
| `core/` | **Commun à tous** : connexion, menu, appels à l'API | Rarement à modifier |
| `styles/` | Couleurs, polices, boutons, tableaux | Toujours `var(--couleur-…)`, jamais une couleur en dur |

Le détail et les choix techniques : [docs/front.md](../docs/front.md).

## Ajouter une page

Les pages du sprint 6 existent déjà : elles affichent « Écran à venir ». Il suffit de remplacer ce contenu.

1. **Créer l'écran** : `npx ng generate component features/sujets/mes-sujets-page`.
2. **Le brancher** : dans `features/sujets/sujets.routes.ts`, remplacer `AConstruirePage` par le nouvel écran et retirer `data`.
3. **Vérifier l'accès** : la route porte `roleGuard('PORTEUR')`. Si l'accès dépend d'un lien avec l'objet (« mon » projet), pas de garde : l'API répond 403 et l'écran l'affiche.
4. **Écran de saisie** : ajouter `freshSessionGuard` après `roleGuard`. La session est renouvelée avant la saisie, pas pendant.
5. **Nouvelle entrée de menu** : l'ajouter dans `core/layout/side-nav/navigation.ts`, après la route. Un test échoue si la route manque.

Cacher un bouton ou une page n'est pas une protection : **le back-end contrôle chaque droit**.

## Lire des données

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

## Envoyer des données

Copier `submit()` dans `features/catalogue/catalogue-page.ts` : il affiche les erreurs de saisie, bloque le double envoi, et montre le refus du serveur sans perdre la saisie.

- `readyToSend(form)` fait apparaître les erreurs de saisie et dit si l'envoi est possible.
- `showRefusal(form, toApiFailure(error))` place chaque refus du serveur sous son champ, et donne le message à afficher en haut du formulaire.
- **Donner aux champs du formulaire le même nom que dans la requête** (`title`, `skills.0.level`…) : c'est ainsi que le refus trouve sa place. Un refus sans champ correspondant s'affiche en haut.

## Composants communs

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
npm test                  # tests unitaires
npm run format            # mise en forme, avant chaque commit
```

Les tests de bout en bout, dans un vrai navigateur : [docs/front.md](../docs/front.md#tests-de-bout-en-bout).
