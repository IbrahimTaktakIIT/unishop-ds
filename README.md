# UniShop : évolution de l'architecture d'une application web

Devoir surveillé du module Architecture logicielle, 2ème année Génie Logiciel (GLID), groupe 1.

**Réalisé par :** Yessmine Kammoun, Ibrahim Taktak, Mohamed Amine Chouaya

On part du code de UniShop donné au TP 1 et on le fait évoluer en quatre étapes. Chaque dossier contient la version complète d'une étape, avec ses preuves (captures, journaux, résultats des tests).

| Évaluation | Ce qui est fait | Code | Compte rendu |
|---|---|---|---|
| 1 | Déploiement de `UniShop.war` sur Tomcat 11 | [eval1-deploiement](eval1-deploiement/) | [Word](comptes-rendus/CR-Evaluation1-Deploiement-Tomcat.docx) |
| 2 | Refactoring en couches et API REST (Spring Boot) | [eval2-api-rest](eval2-api-rest/) | [Word](comptes-rendus/CR-Evaluation2-Refactoring-API-REST.docx) |
| 3 | SOA : processus BPMN (Camunda) qui appelle l'API REST | [eval3-soa-bpmn](eval3-soa-bpmn/) | [Word](comptes-rendus/CR-Evaluation3-SOA-BPMN.docx) |
| 4 | Microservices : catalogue, commandes et passerelle | [eval4-microservices](eval4-microservices/) | [Word](comptes-rendus/CR-Evaluation4-Microservices.docx) |

## Prérequis

- JDK 17 ou plus
- MySQL 8
- Tomcat 11 (évaluation 1 seulement)

Maven n'est pas nécessaire, chaque projet Spring Boot contient `mvnw`.

## Lancer les tests

Dans le dossier d'un projet Spring Boot, par exemple `eval2-api-rest/unishop-api` :

```powershell
.\mvnw.cmd test
```

## Lancer l'application

Les étapes sont dans le `COMPTE_RENDU.md` de chaque dossier. Sous Windows, `DEMARRER.bat` lance tout et `ARRETER.bat` arrête tout, voir [COMMENT-LANCER.md](COMMENT-LANCER.md).
