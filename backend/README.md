# Back-end du Portail

Spring Boot 4.1, Java 25, PostgreSQL 18. Pour le lancer : [README principal](../README.md#démarrer).

L'API écoute sur `http://127.0.0.1:9001`. Chaque appel porte un jeton : sans lui, elle répond **401**.

## Essayer une route avec Swagger

La page s'ouvre au démarrage si `BSF_SWAGGER=true` dans `.env`. Sinon : `http://localhost:9001`.

1. Se connecter au Portail, `http://localhost:4200`.
2. Appuyer sur F12, onglet « Console », et taper `copy(sessionStorage.getItem('access_token'))` : le jeton est copié.
3. Dans Swagger, cliquer sur « Authorize », coller le jeton, valider.

Le jeton dure 30 minutes. Il vaut un mot de passe : ne pas le partager.

## Où écrire son code

| Dossier | Contenu |
|---|---|
| `domain/` | **Commun à tous** : sujet, projet, jalon, équipe, historique, et les changements de statut |
| `directory/` | **Commun à tous** : l'annuaire, pour afficher un nom |
| `program/` | Une route complète, à copier |
| `subject/`, `qualification/`, `project/`… | **Le vôtre** : un dossier par sujet métier, à créer |

## Écrire une route

1. Copier `program/`. Chaque fichier a un seul rôle : `Controller` reçoit l'appel, `Service` porte les règles, `Repository` lit la base, `Response` est ce qu'on renvoie.
2. Dire qui peut appeler, avec `@PreAuthorize`. **Un test échoue si on l'oublie.**
3. Lui donner un titre pour Swagger : `@Operation(summary = "Lister mes sujets")`. Le reste de la page se remplit seul.
4. Vérifier dans le service le lien avec l'objet : *son* sujet, *sa* formation.
5. Tester le cas normal, le refus (403) et l'objet introuvable (404).

| Besoin | Code |
|---|---|
| Réserver à un rôle | `@PreAuthorize("hasRole('PORTEUR')")` |
| Savoir qui appelle | `@AuthenticationPrincipal CurrentUser user` |
| Vérifier les champs reçus | `@Valid`, puis `@NotBlank(message = "obligatoire")`, `@Size`… |
| Écrire en base | `@Transactional` sur la méthode du service |
| Refuser : pas le droit | `throw ApiException.forbidden("…")` |
| Refuser : n'existe pas | `throw ApiException.notFound("…")` |
| Refuser : un champ ne va pas | `throw ApiException.invalidField("sponsorId", "compte inconnu")` |
| Refuser : pas dans cet état | `throw ApiException.conflict("CODE", "…")` |
| Afficher des noms | `directory.names(ids)`, un seul appel pour toute une liste |

Ces refus deviennent seuls des réponses au bon format, et le front sait les afficher.

## Changer un statut

Toujours par `StatusEngine`. Il vérifie que le changement existe, que la personne en a le droit et que le motif est là, puis il écrit l'historique.

| Besoin | Code |
|---|---|
| Déposer un sujet | `engine.deposit(…)` |
| Qualifier, refuser, ajourner, resoumettre | `engine.change(subject, …)` |
| Orienter | `engine.orient(subject, …)` |
| Cadrer : le sujet devient un projet | `engine.frame(subject, …)` |
| Faire avancer un projet | `engine.change(project, …)` |
| Savoir quels boutons afficher | `engine.possible(subject, user)` |

Qui a le droit de faire quoi : `domain/Transition.java`, une ligne par changement.

Exemple complet, une décision sur un sujet :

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

**À écrire dans chaque story** : la route et son écran, qui a le droit de **lire**, la longueur des champs, l'existence du sponsor et de l'entité, les règles d'équipe (5 membres au plus, un seul projet à la fois).

## Pièges

- Dans un corps de requête, écrire `Integer` et non `int`. Un `int` absent rend toute la requête illisible.
- Étendre `Repository`, jamais `JpaRepository` : rien ne se supprime dans le Portail, et la base le refuse.
- Pour la même raison, pas de `cascade = REMOVE` ni d'`orphanRemoval`.
- `updated_at` est rempli par la base : ne jamais l'écrire.
- Une table ou une colonne manque ? Écrire une [migration](../docs/base-de-donnees.md#schéma-et-migrations). Une migration fusionnée ne se modifie jamais.

## Tests

```bash
./mvnw test                   # Docker doit tourner
```

Ils utilisent un vrai PostgreSQL, dans des bases jetables. Sans Docker, désigner un serveur PostgreSQL 18 avec la variable `BSF_TEST_POSTGRES_URL` :
`jdbc:postgresql://localhost:5432/postgres?user=postgres&password=...`
