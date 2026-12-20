# Lancer le projet sous Windows

1. Double-cliquer sur `DEMARRER.bat` et attendre environ une minute. Les pages s'ouvrent à la fin.
2. Pour arrêter, double-cliquer sur `ARRETER.bat`.

Pour repartir avec une base vide : `.\DEMARRER.ps1 -Reset`

## Adresses

| Partie | Adresse |
|---|---|
| Base MySQL de démonstration | port 3399 |
| Évaluation 1 : application web sur Tomcat | http://localhost:8088/UniShop/produits |
| Évaluation 2 : API REST (Swagger) | http://localhost:8090/swagger-ui.html |
| Évaluation 3 : Camunda | http://localhost:8095/camunda |
| Évaluation 4 : passerelle | http://localhost:8888/api/produits |

## Essayer

**Évaluation 1.** Ouvrir un produit, le commander et vérifier que le stock baisse.

**Évaluation 2.** Dans Swagger, tester `GET /api/produits`, puis `POST /api/commandes` avec :

```json
{ "nom": "Test", "email": "test@example.com", "lignes": [ { "produitId": 2, "quantite": 1 } ] }
```

**Évaluation 3.** Se connecter à Camunda avec le compte local `demo` / `demo`. Dans Tasklist, choisir « Start process », puis « Commande UniShop », avec le produit 1 et la quantité 1. Comme le montant dépasse 500 DT, la commande attend une validation : la prendre avec « Claim », cocher la case, puis « Complete ». Le diagramme est visible dans Cockpit.

**Évaluation 4.** L'adresse affiche la liste des produits, fournie par le service catalogue à travers la passerelle.

## En cas de problème

- « Ports deja utilises » : lancer `ARRETER.bat` puis recommencer.
- Les journaux sont dans le dossier `run\`.
