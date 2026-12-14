# How to run and try the project

## Start and stop

1. Double-click **`DEMARRER.bat`** and wait (about 1 minute) until it says everything is started. It opens the pages.
2. When you are done, double-click **`ARRETER.bat`**.

To start again with a fresh database: `.\DEMARRER.ps1 -Reset`

## What actually runs

Each part is a small **server** on your PC. Your browser talks to it on a "port" (the number after `localhost:`).

| Part | What it is | Address |
|---|---|---|
| Database | a demo MySQL, separate from your usual one | port 3399 |
| Eval 1 | the original web shop, inside Tomcat | http://localhost:8088/UniShop/produits |
| Eval 2 | the same shop as an API: it returns data, not pages | http://localhost:8090/swagger-ui.html |
| Eval 3 | a workflow engine that calls the API step by step | http://localhost:8095/camunda |
| Eval 4 | the shop cut into 2 services behind 1 gateway | http://localhost:8888/api/produits |

```
Eval 1:  browser -> Tomcat (pages + logic) -> database
Eval 2:  client  -> API :8090 -> database
Eval 3:  client  -> workflow :8095 -> API :8090 -> database
Eval 4:  client  -> gateway :8888 -> catalogue :8081 -> its database
                                  -> orders    :8082 -> its database
```

## What to try

**Eval 1.** Click "Voir le produit", order it, and see the stock go down.

**Eval 2.** In Swagger, open `GET /api/produits`, click **Try it out**, then **Execute**. Then try `POST /api/commandes` with:

```json
{ "nom": "Test", "email": "test@example.com", "lignes": [ { "produitId": 2, "quantite": 1 } ] }
```

**Eval 3.** Log in to Camunda with `demo` / `demo` (local demo account). Open **Tasklist**: an order of 500 DT or more waits for you. Click it, **Claim**, tick the box, **Complete**. In **Cockpit** you can see the process diagram.

To create such an order: **Tasklist → Start process → Commande UniShop**, with product `1` and quantity `1`.

**Eval 4.** The address shows the product list as JSON. It comes from the catalogue service, through the gateway.

## If something fails

- "Ports deja utilises": run `ARRETER.bat`, then start again.
- Logs are in the `run\` folder.
