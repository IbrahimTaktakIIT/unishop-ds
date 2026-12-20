# Évaluation 1 — Déploiement de UniShop sur Apache Tomcat

**Étudiant(s) :** Yessmine Kammoun, Ibrahim Taktak, Mohamed Amine Chouaya (2ème année Génie Logiciel, GLID G1)  **Module :** Architecture logicielle

## 1. Objectif et environnement
Déployer `UniShop.war` sur un serveur d'applications, vérifier son fonctionnement et analyser les
difficultés rencontrées.

| Élément | Version utilisée |
|---|---|
| Serveur d'applications | Apache Tomcat 11.0.27 (Servlet 6.1) |
| Java | JDK 17 (Temurin) |
| Base de données | MySQL 8.0, instance de test sur le port 3399 |
| Application | `UniShop.war` (Servlets, JSP, JDBC), contexte `/UniShop` |

## 2. Architecture déployée
```text
Navigateur ──HTTP──► Tomcat (conteneur de servlets)
                        └── UniShop.war : Servlets → DAO → JDBC ──► MySQL (unishop_db)
                            $CATALINA_BASE/lib : pilote MySQL
```

## 3. Étapes de déploiement
1. Créer la base : exécuter `unishop_db.sql`, puis `preparer-base.sql` (compte `unishop_user` limité à
   SELECT, INSERT, UPDATE).
2. Ajouter le pilote `mysql-connector-j` dans `$CATALINA_BASE/lib` (il n'est pas dans le WAR).
3. Renseigner `WEB-INF/classes/db.properties` (URL, utilisateur, mot de passe).
4. Copier le WAR dans `webapps/` et démarrer Tomcat.
5. Ouvrir `http://localhost:<port>/UniShop/produits`.

Ces étapes sont automatisées par `deployer.ps1`, qui crée une instance Tomcat isolée (`CATALINA_BASE`) sans
modifier l'installation :

```powershell
.\reconstruire-war.ps1 -TomcatHome "C:\chemin\apache-tomcat-11.0.27"
.\deployer.ps1 -TomcatHome "C:\chemin\apache-tomcat-11.0.27" -HttpPort 18080 -DbPort 3307 -DbPassword "unishop_pwd" -War "$PWD\UniShop-corrige.war"
```

## 4. Difficultés rencontrées (reproduites et capturées)

### 4.1 Le code source fourni ne compile pas
`CommandeServlet.java`, ligne 34 : `\.` n'est pas un échappement Java valide
([sortie de javac](preuves/00-compilation-source.txt)).
**Solution :** doubler les barres obliques : `"^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"`.

### 4.2 Pilote JDBC absent du WAR
`ExceptionInInitializerError` puis `NoClassDefFoundError` sur `DBUtil`, HTTP 500.
**Solution :** placer le pilote dans `$CATALINA_BASE/lib`.

![Pilote absent](preuves/01-pilote-mysql-absent.png)

### 4.3 Mauvais port MySQL
`Communications link failure` : le WAR vise `localhost:3306`, or aucun serveur n'y écoutait (le service
MySQL de ce poste écoute sur 3307).
**Solution :** adapter `db.url`.

![Mauvais port](preuves/02-mauvais-port-mysql.png)

### 4.4 Identifiants par défaut
`Access denied for user 'unishop_user'` : le mot de passe livré est `CHANGE_ME`.
**Solution :** créer le compte dédié et renseigner `db.properties`.

![Accès refusé](preuves/03-mot-de-passe-refuse.png)

### 4.5 Le WAR fourni est incompatible avec l'API Servlet
Configuration correcte, mais toutes les pages avec affichage répondent 500 :
`NoSuchMethodError: RequestDispatcher.forward(HttpServletRequest, HttpServletResponse)`.
La vraie signature est `forward(ServletRequest, ServletResponse)`. Les classes du WAR ont donc été compilées
contre une API différente de celle du conteneur (son `README_DEPLOIEMENT.txt` indique d'ailleurs que
l'exécution n'a pas pu être testée). Une compilation réussie ne garantit pas que le code s'exécute sur le
serveur cible.
**Solution :** recompiler les sources corrigées contre `servlet-api.jar` de Tomcat
(`reconstruire-war.ps1` → `UniShop-corrige.war`, mêmes JSP et ressources).

![NoSuchMethodError](preuves/04-war-fourni-NoSuchMethodError.png)

### 4.6 Port HTTP déjà occupé
Le port 8080 de ce poste est pris par le listener Oracle (`TNSLSNR.EXE`) :
`BindException: Address already in use` ([journal](preuves/12-port-8080-occupe.log)).
**Solution :** changer le port du connecteur (`-HttpPort 18080`).

### 4.7 Configuration héritée d'une autre machine
Un `bin\setenv.bat` de l'installation Tomcat imposait le `JAVA_HOME` et le `CATALINA_HOME` d'un autre PC :
le serveur ne démarrait pas (`Cannot find … setclasspath.bat`).
**Solution :** `CATALINA_BASE\bin\setenv.bat` propre à l'instance.

## 5. Vérification fonctionnelle (WAR corrigé)

| Test | Résultat |
|---|---|
| `GET /produits` | 200, 4 produits |
| `GET /recherche?q=Accessoires` | 200 |
| `GET /produit?id=1` | 200 |
| `GET /commande?id=2` | 200 |
| `GET /produit?id=999` | 404 |
| `GET /produit?id=abc` | 400 |
| `POST /commande` (quantité 3) | confirmation, stock 34 → 31 |
| `POST /commande` (quantité 1000) | refusée : « Stock insuffisant » |

![Catalogue](preuves/05-catalogue.png)
![Recherche](preuves/06-recherche.png)
![Détail](preuves/07-detail-produit.png)
![Formulaire](preuves/08-formulaire-commande.png)
![Confirmation](preuves/09-confirmation-commande.png)
![Stock après commande](preuves/10-stock-apres-commande.png)

## 6. Synthèse des challenges d'un déploiement web

| Domaine | Constat sur UniShop | Bonne pratique |
|---|---|---|
| Configuration | `db.properties` figé dans le WAR | externaliser (variables d'environnement, JNDI) |
| Dépendances | pilote absent du WAR | déclarer les dépendances et construire avec Maven |
| Environnement d'exécution | versions Java / Servlet, `setenv.bat` d'un autre PC | figer les versions, conteneuriser |
| Compatibilité binaire | `NoSuchMethodError` | compiler contre la même API que le serveur, tester le WAR |
| Base de données | port, compte, droits, jeu de caractères | compte dédié, script versionné, pool de connexions |
| Ports | conflit sur 8080 | port paramétrable |
| Journaux | la cause réelle est dans « cause mère » et `logs/` | lire les logs, ne pas se fier au message HTTP |
| Gestion des erreurs | les traces Java sont affichées au navigateur | pages d'erreur dédiées (`<error-page>`) |
| Sécurité | pas de HTTPS, ni authentification, ni CSRF | à ajouter avant toute mise en production |

## 7. Conclusion
Déployer, ce n'est pas seulement copier un WAR : l'application dépend du serveur, de la version de l'API, du
pilote, de la base, du réseau et de la configuration. Ces couplages motivent le refactoring et l'API REST de
l'évaluation 2.
