# Microservice Paiement

Spring Boot 3.2 · Java 17 · MySQL (`db_payment`) · Eureka Client · Actuator

## Lancer
1. Démarrer MySQL (la base `db_payment` est créée automatiquement).
2. Démarrer les 2 serveurs Eureka (ports 8761 et 8762), puis :
```bash
mvn spring-boot:run                                                    # instance 1 -> 8085
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8086     # instance 2 -> 8086
```
Dashboard : http://localhost:8761 et http://localhost:8762 (PAIEMENT-SERVICE avec 2 instances).

## API (base `/api/v1`)
| Méthode | URL | Action |
|---|---|---|
| POST | /portefeuilles/{utilisateurId} | créer le portefeuille |
| GET | /portefeuilles/{utilisateurId} | solde et montant bloqué |
| POST | /portefeuilles/{utilisateurId}/recharges | recharger (201) |
| GET | /portefeuilles/{utilisateurId}/transactions | historique |
| POST | /paiements/blocage | bloquer le montant (201, 402 si solde insuffisant) |
| POST | /retraits | demander un retrait |
| GET | /retraits, /retraits/{id} | lister, suivre |
| PATCH | /retraits/{id}/traitement | `{"statut":"VALIDEE"}` ou `"ECHOUEE"` |
| DELETE | /retraits/{id} | supprimer un retrait traité |

## Actuator
/actuator/health, /info, /metrics, /env, /beans, /mappings, /loggers

## Équipe
- (noms des membres)
