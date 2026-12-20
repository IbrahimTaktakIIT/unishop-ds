# Évaluation 4 — Architecture microservices

**Module :** Architecture logicielle — **Étudiant(s) :** Yessmine Kammoun, Ibrahim Taktak, Mohamed Amine Chouaya (2ème année Génie Logiciel, GLID G1)
**Livrables :** [`catalogue-service/`](catalogue-service/), [`commande-service/`](commande-service/), [`gateway/`](gateway/), [`base.sql`](base.sql) — **Preuves :** [`preuves/`](preuves/)

## 1. Identification des services

| Domaine fonctionnel | Données | Opérations | Service |
|---|---|---|---|
| Catalogue et stock | Produit, réservations | consulter, rechercher, réserver, libérer | `catalogue-service` |
| Vente | Client, Commande, lignes | commander, consulter, confirmer, annuler | `commande-service` |

**Pourquoi ces deux-là ?** Ils changent pour des raisons différentes et ont des charges différentes (beaucoup plus de consultations que de commandes). Chacun est propriétaire de ses données.

**Pourquoi pas un service « client » ?** Dans UniShop, le client n'est qu'un nom et un e-mail saisis à la commande : aucune opération propre. Un service séparé ajouterait un appel réseau sans autonomie réelle.

## 2. Schéma architectural

```mermaid
flowchart LR
    C[Clients web / mobile] --> G
    O[Orchestrateur BPMN<br/>évaluation 3] --> G
    G[gateway :8888]
    G -->|/api/produits/**| CAT[catalogue-service :8081]
    G -->|/api/commandes/**| COM[commande-service :8082]
    COM -->|PUT / DELETE /interne/reservations| CAT
    CAT --> DB1[(unishop_catalogue)]
    COM --> DB2[(unishop_commandes)]
```

## 3. Interfaces de communication

**Publiques (via la passerelle)** — le contrat JSON de l'évaluation 2 est conservé à l'identique : mêmes URL, mêmes champs, mêmes codes HTTP, plus `503` quand un service est indisponible.

**Entre services (non exposée par la passerelle)**

| Méthode | URL (catalogue) | Effet | Réponses |
|---|---|---|---|
| PUT | `/interne/reservations/{référence}` | réserve toutes les lignes ou aucune, renvoie noms et prix | 200, 404, 409, 422 |
| DELETE | `/interne/reservations/{référence}` | rend le stock | 204 |

La référence est un UUID choisi par `commande-service` : les deux opérations sont **idempotentes**, donc rejouables sans risque après un délai dépassé.

## 4. Cohérence des données sans transaction unique

Dans le monolithe, commande et stock changeaient dans une seule transaction. Avec deux bases, c'est impossible : on enchaîne des transactions locales et on **compense** en cas d'échec (saga).

```mermaid
sequenceDiagram
    participant C as commande-service
    participant K as catalogue-service
    C->>C: 1. noter la réservation en cours (base commandes)
    C->>K: 2. PUT réservation (délais 2 s / 3 s)
    K-->>C: noms et prix, stock décrémenté
    C->>C: 3. enregistrer la commande et effacer la note (même transaction)
    alt échec ou délai dépassé
        C->>K: DELETE réservation (compensation)
        Note over C,K: si elle échoue, une tâche planifiée la rejoue
    end
```

Si le catalogue refuse (404, 422), rien n'a été réservé : la note est simplement effacée.

## 5. Choix de communication

- **REST synchrone** entre les deux services : le client attend de savoir si sa commande est acceptée. Une file de messages aurait permis d'absorber les pannes, au prix d'une réponse différée et d'un composant de plus.
- **Passerelle** (Spring Cloud Gateway) : une seule adresse pour les clients, les interfaces internes restent cachées, un service arrêté donne 503.
- **Délais d'attente** sur chaque appel : un catalogue lent ne bloque pas indéfiniment les threads des commandes.
- **Une base et un compte par service** : l'isolation est imposée par MySQL, pas seulement par convention.
- **Copie du nom et du prix** dans la ligne de commande : l'historique reste lisible quand le catalogue est arrêté, et le prix payé ne change pas.

## 6. Déployer et tester

Prérequis : JDK 17+, MySQL. Exécuter [`base.sql`](base.sql) avec un compte administrateur (il recrée les deux bases), puis :

```powershell
cd eval4-microservices
.\demarrer.ps1 -DbPort 3306      # construit puis lance les trois services
.\arreter.ps1
```

Point d'entrée : `http://localhost:8888`. Pour rejouer le processus BPMN sur cette architecture, lancer l'orchestrateur avec `$env:UNISHOP_API_URL="http://localhost:8888"`.

## 7. Tests et preuves

| Vérification | Résultat | Preuve |
|---|---|---|
| 4 tests du catalogue, 6 de la saga de commande | 10 réussis | `preuves/tests.txt` |
| Trois processus indépendants | un port chacun | `preuves/deploiement.txt` |
| Parcours complet via la passerelle | codes attendus, stocks vérifiés en base | `preuves/scenario-gateway.txt` |
| 10 commandes simultanées pour un stock de 18 | 6 × 201, 4 × 422 | idem |
| Le compte du catalogue lit la base des commandes | refusé par MySQL (erreur 1142) | idem |
| Échec d'enregistrement après réservation | stock restitué | `preuves/scenario-pannes.txt`, panne 1 |
| Catalogue trop lent | 503, puis stock restitué par la reprise | panne 2 |
| Catalogue arrêté | 503, commandes toujours consultables, reprise au redémarrage | panne 3 |
| Orchestrateur de l'évaluation 3 sans modification de code | commandes confirmées | `preuves/orchestration-sur-microservices.txt` |

Les preuves viennent des JAR construits avec Spring Boot 3.5.6 et Spring Cloud 2025.0.0, sur un MySQL de test. Les captures d'écran sont dans `preuves/captures/`.

## 8. Difficultés et solutions

| Difficulté | Solution |
|---|---|
| Une réponse perdue ne dit pas si le stock a été réservé | référence choisie par l'appelant, opérations idempotentes, note écrite avant l'appel |
| Une libération peut arriver avant la réservation en retard | la référence inconnue est mémorisée comme annulée : la réservation tardive est refusée |
| La reprise pourrait annuler une commande encore en cours d'enregistrement | verrou sur la note ; l'enregistrement échoue si elle a disparu |
| L'en-tête `Location` révélait l'adresse interne (`:8082`) | adresse relative |

## 9. Ce que les microservices coûtent, et limites

- Trois processus, deux bases et une logique de compensation à la place d'une seule transaction : pour la taille actuelle d'UniShop, le monolithe modulaire de l'évaluation 2 serait le choix raisonnable. Le découpage se justifie si le catalogue doit monter en charge ou évoluer seul.
- Cohérence **à terme** : après une panne, du stock peut rester réservé jusqu'à la reprise (environ 40 s).
- Pas d'authentification ; les ports 8081 et 8082 restent joignables en direct (à fermer par le réseau).
- Pas de registre de services ni de déploiement conteneurisé : les adresses sont des variables d'environnement.
