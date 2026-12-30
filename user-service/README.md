# user-service (Python / FastAPI) - microservice partage

Microservice de gestion des utilisateurs, enregistre dans les deux serveurs Eureka.

**Equipe :** Prenom NOM, Prenom NOM, Prenom NOM

## Lancer
    pip install -r requirements.txt
    python run.py 8087          # instance 1
    python run.py 8088          # instance 2 (autre terminal)

Ordre : Eureka 8761 et 8762 -> user-service -> autres microservices.
Pour appeler depuis une autre machine : `set HOST=<votre IP>` avant `python run.py`.
Autre adresse Eureka : `set EUREKA_SERVERS=http://IP:8761/eureka/,http://IP:8762/eureka/`

- Swagger : http://localhost:8087/docs
- Sante   : http://localhost:8087/health
- Info    : http://localhost:8087/info
- Nom Eureka : `USER-SERVICE`

## Modele (conforme au diagramme de classes)
    Utilisateur 1 ----- 0..1 PreferenceVoyage   (composition)
    Role = enumeration : PASSAGER, CONDUCTEUR, ADMIN

## Endpoints
| Methode | URL | Methode du diagramme |
|---|---|---|
| POST | /users | inscrire() |
| GET | /users, /users/{id} | lecture |
| PUT | /users/{id} | modification |
| DELETE | /users/{id} | suppression |
| POST | /users/login | seConnecter() |
| PUT | /users/{id}/desactiver | desactiver() |
| GET | /users/{id}/peut-conduire | peutConduire() |
| GET / PUT / DELETE | /users/{id}/preference | PreferenceVoyage.modifier() |

## Captures
Ajouter ici : dashboard Eureka, /health, /info, Swagger.
