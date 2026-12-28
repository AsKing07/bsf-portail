# ADR-003 — Stratégie d'authentification : durée, déconnexion, clé de signature

- **Date** : 2026-12-27
- **Statut** : **Validée**
- **Auteur** : Charbel Sonon
- **Validée par** : Charbel Sonon, Product Owner junior du Portail, le 2026-12-27 (les trois décisions, une par une). Relecture de l'équipe : à travers la pull request, qui exige une approbation.
- **Ticket** : BSF-54
- **Décisions liées** : D-019 (OIDC), D-040 (page de connexion dans `bsf-auth`), D-042 à D-044 (vérification des jetons, rôles, chemin unique), D-106 (cet ADR)
- **Documents concernés** : registre des décisions, `ARCHITECTURE.md` §7 et §11, contrat `auth/openapi.yaml` de `bsf-contracts`, tickets BSF-84 et BSF-55

> **État du code.** Cet ADR décide ; il ne livre rien. Au 27/12/2026, le jeton dure encore 5 minutes, la clé change à chaque démarrage et le bouton « Se déconnecter » n'existe pas.

---

## En bref

| Sujet | Décision |
|---|---|
| Jeton d'accès | **30 minutes** |
| Session de `bsf-auth` | **8 heures** sans activité : le mot de passe se saisit environ une fois par jour |
| Renouvellement | Par un passage rapide et sans saisie chez `bsf-auth`. Pas de jeton de renouvellement |
| « Se déconnecter » | Ferme la session **commune** au Portail et au Passeport |
| Clé de signature | **Un fichier hors du dépôt**, remplacé seulement en cas de fuite |
| Jetons dans le navigateur | `sessionStorage` : effacés à la fermeture de l'onglet |

---

## Contexte

`bsf-auth` connecte les utilisateurs du Portail et du Passeport avec un seul compte et une seule session. Le principe est acquis ; il restait à fixer ses durées, la déconnexion et la vie de la clé.

**Pourquoi maintenant.** Les comptes sont en base (BSF-53) et l'équipe va écrire les premiers écrans : un formulaire long se conçoit autrement selon la durée du jeton. Le Passeport nous a aussi posé deux questions le 17/12 : comment garder sa session avec un jeton court, et existe-t-il une route de déconnexion ?

**Deux objets à ne pas confondre :**

| | Session de `bsf-auth` | Jeton d'accès |
|---|---|---|
| Où | Un cookie, chez `bsf-auth` | Dans la page du Portail ou du Passeport |
| À quoi il sert | Obtenir un jeton sans ressaisir son mot de passe | Appeler une API |
| Peut-on l'annuler ? | Oui, tout de suite | **Non** : les API le vérifient seules, sans nous appeler (D-042). Il vaut jusqu'à son expiration |

### Ce que le spike BSF-9 a déjà mesuré

Ces points ne sont pas rejugés ici.

| Mesure du 02/11/2026 | Résultat |
|---|---|
| Connexion par redirection, avec code et PKCE | Réussie |
| Jeton vérifié avec la seule clé publique, sans appel à `bsf-auth` | Réussi |
| Second produit connecté sans ressaisir le mot de passe | Réussi |
| Code déjà utilisé, PKCE absent ou faux, signature modifiée | Refusés |

### Ce qui a été vérifié pour cet ADR, le 27/12/2026

Sur `bsf-auth` tel qu'il est dans `main` (Spring Security 7.1.2) :
- le jeton d'accès dure 5 minutes, la valeur par défaut du framework ;
- aucun jeton de renouvellement n'est émis : Spring Authorization Server l'exclut pour un client **public**, c'est-à-dire une application web sans secret ;
- la route de déconnexion standard existe et elle est annoncée par la découverte OIDC : `end_session_endpoint` = `/connect/logout`. Après son appel, la page de connexion est de nouveau demandée.

---

## Décision 1 — Durée du jeton et de la session

Avec 5 minutes, un porteur qui rédige son sujet pendant 10 minutes voit son envoi refusé.

| Option | Avantages | Inconvénients | Coût | Risques |
|---|---|---|---|---|
| **A — Jeton de 30 min, session de 8 h** | Presque toutes les saisies tiennent dans la durée. Aucun mécanisme nouveau | Un compte désactivé, ou un rôle retiré, garde ses droits jusqu'à 30 min | Deux réglages, et un contrôle dans le front | Jeton volé utilisable 30 min au plus |
| **B — Jeton de 5 min, renouvelé automatiquement** | Coupure plus rapide | Le framework n'émet pas de jeton de renouvellement pour nos clients. Il faudrait contourner cette protection, ou ajouter un serveur intermédiaire pour chaque front | Plusieurs jours, sur deux produits | Un jeton de renouvellement volé dure plus longtemps qu'un jeton d'accès |
| **C — Ne rien changer** | Aucun travail | Les saisies de plus de 5 min sont perdues | Nul | Défaut visible en démonstration |

**Décision retenue : A.**
- Jeton d'accès : 30 minutes, pour tous les clients.
- Session de `bsf-auth` : 8 heures sans activité. Le cookie disparaît aussi à la fermeture du navigateur.
- Le front du Portail renouvelle le jeton **à l'ouverture d'un formulaire** s'il expire bientôt, et jamais au milieu d'une saisie.

**Justification.** A règle le problème avec les seules briques prouvées par le spike, dans le temps dont l'équipe dispose avant le prototype du 04/02/2027.

**Compromis accepté.** Une désactivation n'est pas immédiate : jusqu'à 30 minutes dans le Portail et le Passeport. C'est acceptable avec des données fictives. **À revoir avant tout usage de données réelles.**

---

## Décision 2 — « Se déconnecter »

| Option | Avantages | Inconvénients | Coût | Risques |
|---|---|---|---|---|
| **A — Fermer aussi la session commune** | Le mot de passe est redemandé partout : c'est ce que l'utilisateur attend du bouton | Il quitte aussi le Passeport à la prochaine reconnexion | Une adresse de retour à déclarer par client, et le bouton (BSF-84) | Faible : route standard, déjà présente |
| **B — Quitter seulement le Portail** | Le Passeport n'est pas touché | Un clic sur « Se connecter » suffit pour revenir, sans mot de passe | Une ligne dans le front | Compte accessible au suivant sur un poste partagé |

**Décision retenue : A.** Le front efface ses jetons, puis envoie l'utilisateur sur `end_session_endpoint`, avec son `id_token` et une adresse de retour déclarée.

**Compromis accepté.** Un jeton déjà obtenu par le Passeport reste valable jusqu'à son expiration, 30 minutes au plus. Prévenir les autres produits au moment de la déconnexion demanderait un mécanisme de plus dans chacun d'eux.

---

## Décision 3 — Clé de signature

La clé privée signe les jetons ; chaque produit les vérifie avec la clé publique. Aujourd'hui, elle est tirée au hasard à chaque démarrage : un redémarrage annule tous les jetons.

| Option | Avantages | Inconvénients | Coût | Risques |
|---|---|---|---|---|
| **A — Un fichier hors du dépôt**, désigné par `JWT_SIGNING_KEY_PATH` | Survit aux redémarrages. Fonctionne sur tout hébergeur qui sait garder un fichier secret | Le fichier est à protéger et à sauvegarder nous-mêmes | Faible | Fuite si le fichier est commité : `*.pem` et `*.key` sont déjà ignorés par git |
| **B — Un coffre-fort en ligne** | La clé ne sort jamais du coffre | Dépend de l'hébergeur, pas encore choisi (ADR-006). Inutilisable en local | Moyen | Service payant ou quota |

**Décision retenue : A.**
- **En local**, sans fichier, le service crée une clé temporaire et le signale dans ses journaux, sans jamais y écrire la clé. Personne n'a de clé à fabriquer pour développer.
- **Sur un environnement hébergé**, le fichier est obligatoire.
- L'identifiant `kid` se calcule à partir de la clé : même clé, même `kid`.
- **La clé n'est remplacée qu'en cas de fuite.** Pas de rotation périodique.

**En cas de fuite :**
1. Générer une nouvelle clé et remplacer le fichier.
2. Redémarrer `bsf-auth`. L'ancienne clé publique n'est plus publiée.
3. Prévenir le Passeport. Une API qui garde l'ancienne clé en mémoire accepterait encore les faux jetons : elle doit vider son cache ou redémarrer.
4. Tout le monde obtient un nouveau jeton. Aucune donnée n'est perdue.

**Compromis accepté.** Pas de remplacement sans coupure : il faudrait publier deux clés à la fois. Pour un projet qui se termine en avril 2027, ce besoin n'existe pas.

---

## Stockage côté navigateur

Les jetons du Portail sont dans `sessionStorage`, comme depuis BSF-10. Ils sont propres à un onglet et disparaissent avec lui.

L'autre voie sérieuse est un serveur intermédiaire qui garde les jetons et ne donne qu'un cookie au navigateur. Elle protège mieux contre un script malveillant dans la page, mais ajoute un composant par produit. **Compromis accepté** : un tel script pourrait lire le jeton. Nos protections sont l'échappement d'Angular, l'absence de HTML saisi par les utilisateurs et la durée limitée du jeton.

---

## Ce que nous ne faisons pas

| Hors périmètre | Pourquoi |
|---|---|
| Connexion avec le compte de l'école ou de l'entreprise (fédération) | Dépend d'un service que nous ne maîtrisons pas, et d'un accord que personne n'a donné |
| Double authentification | La récupération d'un second facteur perdu coûte plus cher que le facteur lui-même. Données fictives |
| Annulation immédiate d'un jeton | Obligerait chaque API à appeler `bsf-auth` à chaque requête : il deviendrait un point de panne pour les trois produits (D-019) |
| Jeton de renouvellement | Voir la décision 1 |
| Rotation périodique de la clé | Voir la décision 3 |

---

## Conséquences

**Positives**
- Une saisie ordinaire n'est plus interrompue.
- Un redémarrage de `bsf-auth` n'annule plus les jetons.
- Les deux questions du Passeport ont une réponse.

**Négatives, dette assumée**
- Jusqu'à 30 minutes entre une désactivation et son effet.
- La **session** reste en mémoire : après un redémarrage, chacun ressaisit son mot de passe. Si l'hébergement retenu met le service en veille, ce sera fréquent : à examiner dans l'ADR-006.

**Impact sur les autres groupes**

| Produit | Ce qui change |
|---|---|
| **Passeport** | Le jeton dure 30 min. À l'expiration, renvoyer l'utilisateur vers `/oauth2/authorize` par une navigation : il revient avec un jeton, sans saisie. Pour la déconnexion, nous transmettre une adresse de retour. Relire la clé publique quand un `kid` est inconnu. En cas de fuite, vider le cache de la clé dès que nous prévenons |
| **Référentiel** | Rien : son API ne lit pas nos jetons aujourd'hui. S'il les accepte un jour, les mêmes règles s'appliquent |

**Ce qu'il faut mettre à jour**
- `bsf-auth` : durées, clé, adresses de retour après déconnexion.
- `bsf-portail` : renouvellement à l'ouverture d'un formulaire, bouton « Se déconnecter » (BSF-84).
- `bsf-contracts` : durées, déconnexion et remplacement de la clé dans `auth/openapi.yaml`.

## Comment revenir en arrière

- **Durées** : un réglage, quelques minutes.
- **Déconnexion** : une ligne dans le front.
- **Clé** : passer à un coffre-fort ne touche que `bsf-auth`. Les autres produits voient une nouvelle clé publique, comme lors d'un remplacement.

Le seul choix coûteux à défaire serait d'ajouter plus tard un jeton de renouvellement ou un serveur intermédiaire : plusieurs jours, dans chaque front.
