# api-gateway (Atelier 6 - AWD)

Ordre de demarrage : Eureka (8761) -> commande-service (8081, 2 instances conseillees) -> api-gateway (8085).

Acces via la Gateway :
- http://localhost:8085/trajets
- http://localhost:8085/trajets-recurrents
- http://localhost:8085/alertes
- Swagger unifie : http://localhost:8085/swagger-ui.html

Profils : `static` (Partie 2, sans Eureka), `random` (Partie 3 Q3).
Deuxieme instance du microservice : --server.port=8082
