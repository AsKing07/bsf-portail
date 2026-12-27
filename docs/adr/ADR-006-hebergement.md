# ADR-006 — Hébergement

- **Date** : 2026-12-27
- **Statut** : **Validée**
- **Auteur** : Charbel Sonon
- **Validée par** : Charbel Sonon, Product Owner junior du Portail, le 2026-12-27. Relecture de l'équipe : à travers la pull request, qui exige une approbation.
- **Ticket** : BSF-55
- **Décisions liées** : D-018 (échéance), D-096 (deux comptes PostgreSQL), D-106 (clé de signature), D-107 (cet ADR)
- **Documents concernés** : registre des décisions, question ouverte I-07, risque R-20, `ARCHITECTURE.md` §7, tickets BSF-56 et BSF-96

> **État.** Cet ADR décide ; rien n'est déployé. Au 27/12/2026, aucune ressource Azure n'existe, et la première création demandera un accord explicite.

---

## En bref

| Sujet | Décision |
|---|---|
| Applications | **Azure Container Apps**, en Belgique : une image Docker pour `bsf-auth`, une pour `bsf-portail` |
| Base | **PostgreSQL Flexible Server `B1ms`**, en Belgique : un serveur, deux bases |
| Budget | Le crédit étudiant de 100 USD, sans carte bancaire |
| Limite de coût | **Une seule instance par application**, et des alertes de budget posées avant toute autre ressource |
| Repli | Une machine virtuelle gratuite au Danemark, avec les mêmes images |

---

## Contexte

Le Passeport se connecte par `bsf-auth`. Tant que ce service ne tourne que sur nos postes, l'autre groupe doit lancer Docker et une copie de notre code. Le déploiement pilote est fixé au 14/04/2027 et la soutenance finale au 29/04/2027.

L'an dernier, nos hébergements gratuits s'endormaient faute de visites. Un réveil de plusieurs dizaines de secondes devant un jury est un risque connu (R-20).

**Ce que l'hébergement doit fournir :**

| Besoin | Raison |
|---|---|
| Pas de mise en veille pendant les démonstrations | R-20 |
| Un fichier secret qui survit aux redémarrages | La clé de signature (ADR-003) |
| HTTPS et une adresse stable | Connexion OpenID Connect ; l'adresse de `bsf-auth` est configurée chez le Passeport |
| Deux comptes PostgreSQL par base | L'application n'a pas le droit de supprimer (D-096) |
| Tenir jusqu'à fin avril 2027 sans dépense personnelle | Projet étudiant |

### Ce qui a été vérifié le 27/12/2026

Sur l'abonnement Azure for Students, avec des commandes en lecture seule (BSF-56) :
- le crédit est de 100 USD, valable jusqu'au 27/12/2027 ;
- cinq régions sont autorisées : Belgique, Allemagne, Espagne, Danemark, Canada ;
- la base `B1ms`, gratuite 12 mois, est proposée en Belgique et au Danemark ;
- les machines gratuites `B1s` et `B2ats v2` ne sont ouvertes qu'au Danemark ;
- Container Apps existe en Belgique et en Espagne, pas au Danemark.

`bsf-auth` et `bsf-portail` lancés ensemble occupent environ 485 Mo de mémoire, avec une mémoire Java limitée et un seul utilisateur à la fois. Au repos, chacun utilise environ 0,001 processeur.

---

## Options étudiées

Les coûts sont des **estimations**, calculées en partie sur des tarifs publiés pour les États-Unis.

| Option | Avantages | Inconvénients | Coût jusqu'à fin avril | Risques |
|---|---|---|---|---|
| **A — Container Apps et base gratuite, en Belgique** | Pas de serveur à administrer. HTTPS fourni. Un secret se lit comme un fichier | Le coût dépend de l'activité | 40 à 50 USD, pris sur le crédit | Crédit épuisé si les applications travaillent sans arrêt |
| **B — Machine virtuelle et base gratuites, au Danemark** | Presque gratuit. Coût fixe | Système, pare-feu, certificats et mises à jour à notre charge | Environ 15 USD (adresse IP), pris sur le crédit | 1 Go de mémoire, dont la moitié prise par nos deux applications |
| **C — Render, offre payante** | Simple. Connu de l'équipe | Aucun crédit étudiant | Environ 80 USD, de notre poche | Abandon faute de budget |

### Pourquoi pas l'offre gratuite de Render

Elle ne coûte rien, mais elle ne tient pas jusqu'à la soutenance (conditions relevées le 27/12/2026) :
- la base gratuite **expire 30 jours après sa création** : celle du prototype serait perdue avant le pilote ;
- une application s'endort après 15 minutes sans visite et met environ une minute à se réveiller (R-20) ;
- les 750 heures gratuites par mois sont partagées : pas assez pour garder deux applications allumées, qui en demandent environ 1 460.

### Comparaison sur les critères du ticket

| Critère | A | B | C |
|---|---|---|---|
| Mise en veille | Non, avec une instance toujours allumée | Non | Non, en offre payante |
| Persistance de la base | Service géré, séparé des applications | Même service | Service géré |
| Secrets | Secrets de la plateforme, lisibles comme des fichiers | Fichiers sur le disque, à protéger nous-mêmes | Variables et fichiers secrets, non vérifié |
| Quotas gratuits | 180 000 vCPU-secondes et 360 000 Gio-secondes par mois | 750 heures par mois | Aucun |
| Sauvegarde et restauration | Sauvegarde automatique du service PostgreSQL, à tester avant le pilote | Même service | Dépend de l'offre, non vérifié |

---

## Décision retenue

**Option A**, avec l'option B en repli.

### Justification

Personne dans l'équipe n'administre de serveur au quotidien, et le prototype est attendu le 04/02/2027. A nous laisse fournir une image Docker et rien d'autre. Ces images (BSF-96) servent aussi en local et pour le repli : le travail n'est perdu dans aucun cas.

**Compromis accepté.** Le coût varie avec l'activité, alors que B a un coût presque fixe. Nous l'encadrons au lieu de l'éviter.

---

## Tenir le budget jusqu'à la fin

Container Apps facture chaque seconde à l'un de ces trois tarifs :

| État d'une application | Condition | Effet pour nos deux applications |
|---|---|---|
| Arrêtée | Zéro instance | 0 USD |
| Au repos | Aucune requête en cours, moins de 0,01 processeur, moins de 1 000 octets reçus par seconde | Environ 10 USD par mois |
| Active | Tout le reste | Jusqu'à 34 USD par mois si c'est permanent |

Hypothèse : 0,25 processeur et 0,5 Go par application, une seule instance de chaque, allumée en permanence.

**Règles :**
1. **Une instance au maximum par application.** Sans cette limite, la plateforme en ajoute quand le trafic monte, et les 34 USD ne sont plus un plafond. Une seule suffit aussi parce que la session de `bsf-auth` est en mémoire.
2. **Rien ne les appelle en boucle** : ni surveillance externe toutes les minutes, ni page qui se rafraîchit seule.
3. **Des alertes de budget à 25, 50 et 75 USD**, créées avant toute autre ressource. Une alerte prévient, elle ne coupe rien.
4. **La base est créée en `B1ms`, 32 Go, sans haute disponibilité.** Un autre modèle serait payant.
5. **Les images sont publiées sur le registre de GitHub**, gratuit pour un dépôt public.
6. **Le coût est relevé chaque semaine.** Au-delà de 25 USD en un mois, les applications sont arrêtées la nuit et le week-end.
7. **30 USD restent disponibles au 1er avril**, pour le pilote et les soutenances.

---

## Mise en veille

Une instance de chaque application reste allumée : elle ne s'endort pas. Si la règle 6 s'applique, elles sont rallumées **la veille** de chaque démonstration, et la connexion est testée de bout en bout.

---

## Conséquences

**Positives**
- Le Passeport utilisera `bsf-auth` en ligne, sans Docker.
- Une adresse stable en HTTPS, sans certificat à renouveler.

**Négatives, dette assumée**
- Un coût à surveiller chaque semaine.
- Un redémarrage de `bsf-auth` déconnecte tout le monde : la session est en mémoire (ADR-003).
- Le crédit appartient au compte étudiant d'une seule personne.

**Impact sur les autres groupes**
- Le Passeport changera l'adresse de `bsf-auth` dans sa configuration, une seule fois.
- Ses données restent fictives : cet environnement n'est pas autorisé pour des données réelles.

**À contrôler avant ou pendant le premier déploiement**
- PostgreSQL 18 est proposé dans la région, et la base se crée réellement.
- Le second compte PostgreSQL se crée avec les droits prévus.
- L'état « au repos » apparaît bien dans les mesures d'Azure.
- L'hébergement du front Angular, en fichiers statiques, est possible dans une région autorisée. Sinon, l'image de `bsf-portail` le servira.

---

## Comment revenir en arrière

Passer à B demande une machine au Danemark, les mêmes images, un certificat HTTPS et une copie de la base : **un à deux jours**, estimation. L'adresse de `bsf-auth` changerait, et le Passeport devrait la mettre à jour. Un nom de domaine à nous éviterait ce dernier point ; il n'est pas retenu pour l'instant.

**Ce qui déclenche le repli** : une création refusée par Azure, ou un crédit restant inférieur à 30 USD avant le 1er avril.
