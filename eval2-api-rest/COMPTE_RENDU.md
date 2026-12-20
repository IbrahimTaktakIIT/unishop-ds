# Évaluation 2 — Refactoring de UniShop et API REST

**Module :** Architecture logicielle — **Étudiant(s) :** Yessmine Kammoun, Ibrahim Taktak, Mohamed Amine Chouaya (2ème année Génie Logiciel, GLID G1)
**Livrable :** [`unishop-api/`](unishop-api/) (Spring Boot, Java 17) — **Preuves :** [`preuves/`](preuves/)

## 1. Analyse de l'existant

Application d'origine : 4 servlets, 2 DAO JDBC, 1 modèle, des vues JSP.

| Limite constatée | Où | Conséquence |
|---|---|---|
| Les servlets créent elles-mêmes les DAO (`new ProduitDAO()`) | les 4 servlets | couplage fort, impossible à tester sans base |
| Aucune couche service | — | les règles sont dispersées |
| Règles métier partagées entre `CommandeServlet` (saisie) et `CommandeDAO.enregistrer` (stock, client, total) | | responsabilités mélangées |
| `enregistrer` fait tout : lecture, contrôle, 3 insertions, mise à jour du stock | `CommandeDAO` | « God method » |
| Les erreurs métier sont des `SQLException`, dont le message est affiché à l'utilisateur | `CommandeDAO`, `CommandeServlet` | un message technique peut fuiter ; pas de code HTTP adapté |
| Un nouveau client est inséré à chaque commande | `CommandeDAO` | doublons |
| Un seul produit par commande, aucun suivi de statut | formulaire et DAO | fonctionnel limité |
| Connexion ouverte par `DriverManager` à chaque requête | `DBUtil` | pas de pool |
| Mot de passe dans un fichier embarqué dans le WAR | `db.properties` | reconstruction pour changer d'environnement |
| Seule interface : des pages HTML | vues JSP | aucune réutilisation par un autre système |

Point fort conservé : la commande d'origine est déjà transactionnelle et verrouille la ligne produit (`SELECT ... FOR UPDATE`).

## 2. Architecture cible

```
Client HTTP
   │ JSON
controller  ── dto (entrées validées / sorties)
   │
service     ── règles métier et transactions
   │            mapper (entité → dto)
repository  ── Spring Data JPA
   │
MySQL unishop_db   (même schéma qu'à l'évaluation 1)
```

`exception/` centralise les erreurs (`GlobalExceptionHandler`), `config/` la documentation OpenAPI.

### Correspondance ancien → nouveau

| Avant | Après | Principe |
|---|---|---|
| `CatalogueServlet`, `RechercheServlet`, `DetailProduitServlet` | `ProduitController` + `CatalogueService` | séparation des responsabilités |
| `CommandeServlet` | `CommandeController` + `CommandeRequest` | validation déclarative |
| `CommandeDAO.enregistrer` | `CommandeService.passer` + 3 repositories | Extract Class |
| `ProduitDAO` | `ProduitRepository` | injection de dépendances |
| modèle `Produit` | entité `Produit` (`retirerDuStock`, `remettreEnStock`) | la règle est portée par le domaine |
| `SQLException` métier | exceptions métier → 404 / 409 / 422 | gestion d'erreurs uniforme |
| `db.properties` dans le WAR | variables d'environnement `DB_URL`, `DB_USER`, `DB_PASSWORD`, `SERVER_PORT` | configuration externalisée |

### Choix techniques

- **Spring Boot en couches** : injection par constructeur, Tomcat embarqué, pool de connexions (HikariCP).
- **`ddl-auto=validate`** : le schéma reste géré par le script SQL ; l'API refuse de démarrer s'il ne correspond pas.
- **DTO** : les entités JPA ne sont jamais exposées.
- **Verrous pessimistes** : sur les produits (toujours dans l'ordre des identifiants) et sur la commande lors d'un changement de statut.
- **Changements de comportement assumés** : une commande peut contenir plusieurs produits, le client (même nom et e-mail) est réutilisé, et un statut peut évoluer `EN_ATTENTE → CONFIRMEE → ANNULEE` (l'annulation restitue le stock).

## 3. API REST

| Méthode | URL | Rôle | Réponses |
|---|---|---|---|
| GET | `/api/produits?q=` | catalogue, recherche par nom ou catégorie | 200 |
| GET | `/api/produits/{id}` | détail | 200, 400, 404 |
| POST | `/api/commandes` | passer une commande | 201 + `Location`, 400, 404, 422 |
| GET | `/api/commandes` | liste | 200 |
| GET | `/api/commandes/{id}` | détail | 200, 404 |
| PATCH | `/api/commandes/{id}/statut` | confirmer / annuler | 200, 404, 409 |

```json
POST /api/commandes
{ "nom": "Client Test", "email": "client.test@example.com",
  "lignes": [ { "produitId": 2, "quantite": 2 }, { "produitId": 3, "quantite": 1 } ] }
```

## 4. Lancer l'application

Prérequis : JDK 17+, MySQL avec `unishop_db` (scripts `unishop_db.sql` puis `preparer-base.sql` de l'évaluation 1).

```powershell
cd unishop-api
# seulement si MySQL n'écoute pas sur 3306 :
$env:DB_URL="jdbc:mysql://localhost:3307/unishop_db?useSSL=false&allowPublicKeyRetrieval=true"
.\mvnw.cmd spring-boot:run
```

API : `http://localhost:8090` — Swagger UI : `http://localhost:8090/swagger-ui.html` — requêtes prêtes : [`requests.http`](requests.http).

## 5. Tests

| Test | Résultat | Preuve |
|---|---|---|
| 4 tests unitaires de `CommandeService` (sans base ni serveur) | 4 réussis | `preuves/tests-unitaires.txt` |
| Scénario des endpoints, cas nominaux et erreurs, stock vérifié en base | codes attendus | `preuves/scenario-api.txt` |
| 10 commandes simultanées de 3 unités pour un stock de 18 | 6 × 201, 4 × 422, stock 0 (pas de survente) | `preuves/concurrence.txt` |
| 10 annulations simultanées de la même commande | 1 × 200, 9 × 409 | `preuves/concurrence.txt` |

**Conditions d'exécution.** `mvn package` avec Spring Boot 3.5.6 (la version déclarée dans `pom.xml`), JDK 17 ; les preuves viennent du JAR produit, sur une base MySQL de test dédiée. Documentation générée : `preuves/openapi.json`. Les captures d'écran sont dans `preuves/captures/`.

![Swagger UI](preuves/swagger-ui.png)

## 6. Difficultés et solutions

| Difficulté | Solution |
|---|---|
| Noms de tables avec majuscules (`Produit`, `LigneCommande`) que Hibernate renomme par défaut | stratégie de nommage physique standard |
| Clé composée de `LigneCommande` : un même produit envoyé deux fois provoquerait un doublon de clé | regroupement des quantités par produit avant traitement |
| Dates décalées d'une heure avec `serverTimezone=UTC` dans l'URL JDBC | paramètre supprimé |
| 10 annulations simultanées étaient toutes acceptées (200) | verrou sur la commande, puis sur les produits recrédités |

## 7. Limites connues

- Pas d'authentification : `GET /api/commandes` expose les e-mails des clients.
- Pas de pagination ; la liste des commandes génère plusieurs requêtes SQL par commande.
- Les vues JSP ne sont pas reprises : la version refactorée est une API seule.
- Deux toutes premières commandes simultanées d'un même nouveau client peuvent créer deux fiches.

Ces points préparent l'évaluation 3 (orchestration de cette API) et l'évaluation 4 (découpage catalogue / commande).
