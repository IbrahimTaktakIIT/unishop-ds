# Évaluation 3 — Architecture SOA : orchestration BPMN des services UniShop

**Module :** Architecture logicielle — **Étudiant(s) :** Yessmine Kammoun, Ibrahim Taktak, Mohamed Amine Chouaya (2ème année Génie Logiciel, GLID G1)
**Livrables :** [`unishop-orchestrator/`](unishop-orchestrator/) et son processus [`commande-unishop.bpmn`](unishop-orchestrator/src/main/resources/processes/commande-unishop.bpmn) — **Preuves :** [`preuves/`](preuves/)

## 1. Architecture

```
 Client web / mobile          Valideur (Tasklist)        Exploitant (Cockpit)
        │ REST                        │                          │
        ▼                             ▼                          ▼
 ┌───────────────────── unishop-orchestrator :8095 ─────────────────────┐
 │  /api/processus   →   moteur BPMN Camunda 7   →   délégués Java      │
 │                        (état des instances : base H2 propre)         │
 └───────────────────────────────────┬──────────────────────────────────┘
                                     │ REST / JSON
                          UniShop API :8090 (évaluation 2)
                                     │
                              MySQL unishop_db
```

L'orchestrateur **ne lit ni n'écrit la base UniShop** : il compose les services exposés par l'API.

## 2. Principes SOA mis en œuvre

| Principe | Dans le projet |
|---|---|
| Contrat de service | API décrite par OpenAPI ; l'orchestrateur ne connaît que les champs JSON utiles |
| Couplage faible | seul `UniShopClient` parle à l'API ; son adresse est configurable (`UNISHOP_API_URL`) |
| Réutilisation | les mêmes services servent les clients directs et le processus, sans modification de l'API |
| Composition | un service de plus haut niveau (« traiter une commande ») construit à partir de services élémentaires |
| Services sans état, processus avec état | l'API ne garde pas de session ; le moteur conserve l'avancement de chaque commande |
| Exposition | le processus est lui-même un service web : `/api/processus` et l'API REST du moteur (`/engine-rest`) |

**Orchestration, et non chorégraphie :** un chef d'orchestre unique décide de l'ordre des appels, des branchements, des reprises et des erreurs. La logique du parcours est lisible sur un seul diagramme au lieu d'être dispersée dans les services.

## 3. Le processus « Commande UniShop »

![Processus dans Cockpit](preuves/01-cockpit-processus.png)

| Élément BPMN | Service appelé / rôle |
|---|---|
| Événement de début | demande (nom, e-mail, produit, quantité), aussi disponible en formulaire Tasklist |
| Tâche de service « Vérifier le produit et le stock » | `GET /api/produits/{id}` |
| Passerelle « Disponible ? » | rejet immédiat si produit inconnu ou stock insuffisant |
| Passerelle « Montant ≥ seuil ? » | règle métier du processus (500 DT, `UNISHOP_SEUIL`) |
| Tâche utilisateur « Valider la commande » | intervention humaine dans Tasklist ou par l'API |
| Tâche de service « Créer la commande » | `POST /api/commandes` (le stock est décrémenté par l'API) |
| Événement d'erreur « Refus de l'API » | un refus métier (422, 404, 400) mène à la branche de rejet |
| Tâche de service « Confirmer la commande » | `PATCH /api/commandes/{id}/statut` |
| Tâches « Notifier » | notification simulée (journal) |

### Web services exposés par l'orchestrateur

| Méthode | URL | Rôle |
|---|---|---|
| POST | `/api/processus/commandes` | démarre une instance : 202 + `Location` |
| GET | `/api/processus/commandes/{id}` | `EN_COURS`, `EN_ATTENTE_VALIDATION`, `INCIDENT`, `CONFIRMEE`, `REJETEE` |
| GET | `/api/processus/validations` | commandes à valider |
| POST | `/api/processus/validations/{taskId}` | `{ "approuvee": true, "commentaire": "" }` |

## 4. Ce que l'orchestrateur gère (et pas les services)

- **Erreur métier ≠ panne technique.** Un refus de l'API devient une erreur BPMN prévue dans le diagramme. Une panne (API arrêtée, délai dépassé) est réessayée, puis devient un **incident** visible dans Cockpit ; l'instance n'est pas perdue et reprend après intervention.
- **Réessais selon le risque.** Vérifier et confirmer sont rejouables : 3 essais espacés de 10 s. Créer une commande ne l'est pas (un nouvel essai pourrait créer un doublon) : 1 seul essai, puis décision de l'exploitant.
- **Confirmation idempotente :** si l'API répond 409 pour une commande déjà confirmée, c'est un succès.
- **Points de reprise (`asyncBefore`)** avant chaque appel : la requête du client rend la main tout de suite (202) et l'état est sauvegardé entre les étapes.

![Incident dans Cockpit](preuves/02-cockpit-incident.png)
![Validation dans Tasklist](preuves/03-tasklist-validation.png)

## 5. Lancer

Prérequis : JDK 17+, MySQL 8 avec la base `unishop_db` (scripts `unishop_db.sql` puis `preparer-base.sql` du dossier `eval1-deploiement`).

```powershell
# terminal 1 : l'API de l'évaluation 2
cd eval2-api-rest\unishop-api
.\mvnw.cmd spring-boot:run
```

```powershell
# terminal 2 : l'orchestrateur
cd eval3-soa-bpmn\unishop-orchestrator
.\mvnw.cmd spring-boot:run
```

Cockpit et Tasklist : `http://localhost:8095/camunda` (compte local de démonstration défini dans `application.properties`). Exemple de demande :

```json
POST http://localhost:8095/api/processus/commandes
{ "nom": "Client Test", "email": "client.test@example.com", "produitId": 1, "quantite": 1 }
```

## 6. Tests et preuves

| Vérification | Résultat | Preuve |
|---|---|---|
| 7 tests du processus (API bouchonnée), un par chemin | 7 réussis | `preuves/tests-processus.txt` |
| Petite commande | confirmée sans intervention | `preuves/scenarios-processus.txt`, n° 1 |
| Grosse commande approuvée / refusée | confirmée / rejetée sans création | n° 2 et 3 |
| Stock insuffisant, produit inconnu | rejetées dès la vérification | n° 4 et 5 |
| Stock vendu pendant la validation | 422 de l'API → branche d'erreur BPMN | n° 6 |
| Validation faite dans l'écran Tasklist | confirmée | n° 8 |
| API arrêtée puis relancée | incident après 3 essais, puis confirmée | `preuves/scenario-panne.txt` |

Les preuves viennent des JAR construits avec Spring Boot 3.5.6 et Camunda 7.24.0, sur une base MySQL de test. Les captures d'écran sont dans `preuves/captures/`.

## 7. Choix techniques

- **Camunda 7**, moteur du support de cours, **embarqué dans Spring Boot** : un seul `java -jar`, sans installer de serveur Camunda. Le TP de référence utilise la version 7.7 sur Tomcat ; les notions (BPMN, tâches de service Java, Cockpit, Tasklist) sont les mêmes.
- **Délégués Java** plutôt que le connecteur HTTP : code testable, gestion des erreurs et des délais dans une seule classe cliente.
- **Application séparée de l'API** : l'orchestrateur peut évoluer ou être arrêté sans toucher aux services.

## 8. Difficultés et solutions

| Difficulté | Solution |
|---|---|
| Démarrage impossible : aucun `PlatformTransactionManager` pour le moteur | ajout de `spring-boot-starter-jdbc` |
| Tests sans serveur web : l'API REST du moteur (Jersey) ne démarre pas | tests avec un contexte servlet simulé |
| Nombres reçus en `Integer` (JSON) ou `Long` (formulaire) | lecture des variables comme `Number` |
| Le formulaire de validation n'indiquait pas quelle commande valider | champ récapitulatif en lecture seule |

## 9. Limites

- Camunda 7 Community n'est plus maintenu depuis octobre 2025 (bannière visible sur les captures) : une évolution passerait par Camunda 8 ou un moteur compatible.
- Aucune authentification sur `/api/processus` ni `/engine-rest` ; compte de démonstration à changer hors poste local.
- Si la confirmation échoue définitivement, la commande reste `EN_ATTENTE` avec le stock réservé : il faudrait une tâche de compensation (annulation).
- La notification du client est simulée.
