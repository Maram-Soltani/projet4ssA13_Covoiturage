# Guide complet — Microservice Réclamation + Eureka

## 0. Prérequis
JDK 17, Maven, MySQL (XAMPP/WAMP démarré), Postman, Git.
Base de données : `reclamation_db` créée automatiquement (user `root`, mot de passe vide — modifie application.yml sinon).

## 1. Lancer Eureka (2 instances)
Dans le projet Eureka Server du collègue :
1. Vérifie `@EnableEurekaServer` sur la classe main + dépendance `spring-cloud-starter-netflix-eureka-server`.
2. Copie `eureka-server-config/application-peer1.yml` et `application-peer2.yml` dans `src/main/resources/`.
3. Fichier hosts (ouvrir Notepad en administrateur) `C:\Windows\System32\drivers\etc\hosts` :
   ```
   127.0.0.1 peer1
   127.0.0.1 peer2
   ```
   (Linux/Mac : /etc/hosts)
4. Lancer deux terminaux :
   ```
   mvn spring-boot:run -Dspring-boot.run.profiles=peer1
   mvn spring-boot:run -Dspring-boot.run.profiles=peer2
   ```
   (IntelliJ : Run config → Active profiles = peer1 / peer2)
5. Ouvrir http://localhost:8761 et http://localhost:8762 : chaque dashboard doit lister l'autre dans "DS Replicas".

## 2. Lancer le MS Réclamation (2 instances)
```
mvn clean install
mvn spring-boot:run                                   # port 8083
mvn spring-boot:run -Dspring-boot.run.arguments=--PORT=8084   # 2e instance port 8084
```
(IntelliJ : Run config → Environment variables `PORT=8084`, ou duplique la config.)
Dans Eureka tu verras `RECLAMATION-SERVICE` avec 2 instances : `RECLAMATION-SERVICE:8083` et `:8084`.
Le defaultZone contient les 2 Eureka, donc le MS s'enregistre sur les deux.

## 3. Tests Postman
Importer `postman/Reclamation.postman_collection.json` (variable `base` = http://localhost:8083).
Ordre : 1 Create → 2 Get all → 3 Get by id → 4 Update → 5 Change statut → 6 Suivis → 7 Add reponse → 8 Get reponses → 9 Update reponse → 10 Add decision (statut passe automatiquement à RESOLUE) → 11 Get decision → 12/13 Delete.
Codes attendus : POST = 201, GET/PUT/PATCH = 200, DELETE = 204, id inexistant = 404, champ obligatoire manquant = 400, 2e décision sur la même réclamation = 409.

## 4. Actuator (captures d'écran)
- /actuator            (liste des endpoints)
- /actuator/health     (status UP + db + discoveryComposite)
- /actuator/info
- /actuator/metrics    puis /actuator/metrics/jvm.memory.used
- /actuator/env, /actuator/beans, /actuator/mappings, /actuator/loggers, /actuator/threaddump
Faire les captures sur 8083 (et 8084 si besoin).

## 5. Intégration avec les autres MS (Feign)
Dans `client/*.java` adapte `name` (nom Eureka du MS du collègue en majuscules, spring.application.name) et les chemins.
Puis dans application.yml : `reclamation.verify-external: true` → la création vérifie que l'utilisateur existe.

## 6. Checklist du homework
- [ ] Eureka x2 (8761, 8762) visibles et répliqués
- [ ] Tous les MS de l'équipe + MS partagé (autre techno) enregistrés dans le dashboard en même temps
- [ ] 2 instances de 2 MS (ex. Réclamation 8083/8084 + un autre)
- [ ] Capture dashboard Eureka dans README + Blackboard
- [ ] Capture Actuator (health, metrics, ...)
- [ ] Push GitHub avec noms des membres dans README

## 7. Git
```
git init
git add .
git commit -m "feat: microservice reclamation + eureka client + actuator"
git branch -M main
git remote add origin https://github.com/<user>/<repo>.git
git push -u origin main
```
Ajoute un `.gitignore` (target/, .idea/, *.iml) et un dossier `docs/` pour les captures.

## 8. README type
```
# Projet Microservices — Équipe XYZ
Membres : Nom1, Nom2, Nom3, Nom4
## Architecture
Eureka x2 (8761/8762) | Microservice Utilisateur | Trajet | Reservation | Reclamation | MS partagé (techno)
## Dashboard Eureka
![eureka](docs/eureka-dashboard.png)
## Actuator
![health](docs/actuator-health.png)
## Lancement
...
```
