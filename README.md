# Webnet Billetterie

Application de billetterie d'événements en **Java 21 / Spring Boot 4.2**, construite pour apprendre l'écosystème Java en venant de PHP/Symfony.

- Documentation : espace Confluence [WEBNET](https://jrouzot.atlassian.net/wiki/spaces/WEBNET)
- Tickets : projet Jira [WJ](https://jrouzot.atlassian.net/jira/software/projects/WJ)

## Prérequis

- Java 21 (`java -version`)
- Docker (services de développement via `compose.yaml`, tests d'intégration via Testcontainers)

Maven n'est pas à installer : le projet embarque son wrapper `./mvnw`.

## Premier lancement

```sh
cp .env.example .env        # identifiants locaux, jamais commités
./mvnw spring-boot:run      # démarre aussi Postgres, RabbitMQ et Mailpit via Docker Compose
```

## Commandes

| Commande | Rôle | Équivalent Symfony |
|---|---|---|
| `./mvnw verify` | compile et lance tous les tests | `composer install` + `phpunit` |
| `./mvnw spring-boot:run` | démarre l'application et les services de `compose.yaml` | `symfony serve` + `docker compose up` |
| `./mvnw spring-boot:test-run` | démarre l'application avec des conteneurs jetables (données perdues à l'arrêt) | — |
| `docker compose up -d` / `down` | démarre / arrête les services à la main | idem |

## Services de développement

| Service | Accès | Identifiants |
|---|---|---|
| PostgreSQL 16 | `localhost:5433` | voir `.env` |
| RabbitMQ (administration) | http://localhost:15672 | voir `.env` |
| Mailpit (emails capturés) | http://localhost:8025 | — |

Postgres écoute sur 5433 et non 5432 pour cohabiter avec un autre Postgres local ; tous les ports se changent dans `.env`.

## Règles de contribution

Une branche par ticket (`feature/WJ-xx-…`), une PR relue par `/ship`, aucune fusion tant que `/ship` ou la CI signalent une erreur. Détails : page « Conventions de travail » sur Confluence.
