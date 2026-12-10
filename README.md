# Webnet Billetterie

Application de billetterie d'événements en **Java 21 / Spring Boot 4.2**, construite pour apprendre l'écosystème Java en venant de PHP/Symfony.

- Documentation : espace Confluence [WEBNET](https://jrouzot.atlassian.net/wiki/spaces/WEBNET)
- Tickets : projet Jira [WJ](https://jrouzot.atlassian.net/jira/software/projects/WJ)

## Prérequis

- Java 21 (`java -version`)
- Docker (tests d'intégration via Testcontainers)

Maven n'est pas à installer : le projet embarque son wrapper `./mvnw`.

## Commandes

| Commande | Rôle | Équivalent Symfony |
|---|---|---|
| `./mvnw verify` | compile et lance tous les tests | `composer install` + `phpunit` |
| `./mvnw spring-boot:test-run` | démarre l'application avec Postgres et RabbitMQ en conteneurs jetables (Docker requis) | `symfony serve` |

> `./mvnw spring-boot:run` ne fonctionne pas encore : la base et RabbitMQ de développement arrivent avec Docker Compose (WJ-10) et la configuration des profils (WJ-11). D'ici là, utiliser `spring-boot:test-run`.

## Règles de contribution

Une branche par ticket (`feature/WJ-xx-…`), une PR relue par `/ship`, aucune fusion tant que `/ship` ou la CI signalent une erreur. Détails : page « Conventions de travail » sur Confluence.
