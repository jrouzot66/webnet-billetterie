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
| `./mvnw verify` | compile (avec Error Prone), lance tous les tests, vérifie le format et la couverture | `composer install` + `phpstan` + `phpunit` + `php-cs-fixer --dry-run` |
| `./mvnw spotless:apply` | reformate le code (google-java-format) | `php-cs-fixer fix` |
| `./mvnw spring-boot:run` | démarre l'application et les services de `compose.yaml` | `symfony serve` + `docker compose up` |
| `./mvnw spring-boot:test-run` | démarre l'application avec des conteneurs jetables (données perdues à l'arrêt) | — |
| `docker compose up -d` / `down` | démarre / arrête les services à la main | idem |

## Services de développement

| Service | Accès (port par défaut) | Variable du port | Identifiants |
|---|---|---|---|
| PostgreSQL 16 | `localhost:5433` | `POSTGRES_PORT` | voir `.env` |
| RabbitMQ (administration) | http://localhost:15672 | `RABBITMQ_UI_PORT` | voir `.env` |
| Mailpit (emails capturés) | http://localhost:8025 | `MAILPIT_UI_PORT` | — |

Postgres écoute sur 5433 et non 5432 pour cohabiter avec un autre Postgres local. En profil `dev`, l'application envoie ses emails à Mailpit.

## API

- **Swagger UI** (profil `dev` uniquement) : http://localhost:8080/swagger-ui.html, description OpenAPI sur `/v3/api-docs` (≈ NelmioApiDocBundle). Absent en test et en production.
- **Erreurs** : toutes au format ProblemDetail (RFC 9457, `application/problem+json`), par `ApiExceptionHandler`. Le domaine lève `NotFoundException` (404), `ConflictException` (409) ou `BusinessRuleViolationException` (422) ; un corps invalide donne 400 avec la liste des champs dans `errors`.

## Configuration et profils

| Fichier | Rôle | Équivalent Symfony |
|---|---|---|
| `src/main/resources/application.yml` | réglages communs à tous les environnements | `config/packages/*.yaml` |
| `src/main/resources/application-dev.yml` | poste de dev : Docker Compose, Mailpit, logs détaillés | `config/packages/dev/` |
| `src/test/resources/application-test.yml` | tests : conteneurs jetables, jamais la base de dev | `config/packages/test/` + `.env.test` |

- Le profil `dev` est actif quand aucun n'est demandé. Pour un autre : `./mvnw spring-boot:run -Dspring-boot.run.profiles=…` ou `SPRING_PROFILES_ACTIVE`. Seul `dev` sait démarrer Postgres et RabbitMQ : un autre profil doit fournir ses propres connexions, ou s'ajouter à `dev` (`-Dspring-boot.run.profiles=dev,autre`).
- Le jar de production n'embarque pas Docker Compose : lancé sans profil ni connexion, il refuse de démarrer au lieu de tourner en mode dev.
- En `dev`, Spring lit aussi le `.env` : un port changé dans `.env` vaut pour Docker Compose et pour l'application.
- Les tests activent `test` avec `@ActiveProfiles("test")`, et `./mvnw spring-boot:test-run` aussi.
- Les réglages métier (clé `billetterie:`) sont lus par `BilletterieProperties`, typés et validés au démarrage : une valeur invalide empêche l'application de démarrer.
- Aucun secret dans ces fichiers : les connexions à Postgres et RabbitMQ viennent de Docker Compose (dev) ou de Testcontainers (tests).

Postgres et RabbitMQ n'appliquent les identifiants de `.env` qu'au premier démarrage : pour les changer ensuite, `docker compose down -v` (efface les données).

## Architecture

Monolithe modulaire (Spring Modulith) : un module par sous-package de `fr.webnet.billetterie`, découpé en couches hexagonales.

```
fr.webnet.billetterie
├── catalog / identity / booking / pricing / payment / ticketing / notification
│   ├── (racine du module)  API publique : seule partie visible des autres modules
│   ├── domain              Java pur, sans Spring ni JPA
│   ├── application         cas d'usage, ports
│   ├── infrastructure      JPA, RabbitMQ, clients externes
│   └── web                 contrôleurs REST
└── shared                  noyau partagé (Money, identifiants), ouvert à tous, ne dépend de personne
```

Ces règles sont vérifiées par des tests, pas par la discipline (≈ deptrac) :

| Test | Vérifie |
|---|---|
| `ModularityTests` | frontières entre modules : pas d'accès aux classes internes d'un autre module, pas de cycle (Spring Modulith) |
| `ArchitectureTests` | couches d'un module : le domaine ne dépend ni de Spring, ni de JPA, ni des autres couches (ArchUnit) |

`./mvnw test` génère aussi le diagramme des modules dans `target/spring-modulith-docs/` (PlantUML).

## Qualité et CI

`./mvnw verify` échoue si l'un de ces contrôles échoue. La CI GitHub Actions (`.github/workflows/ci.yml`) lance la même commande sur chaque PR.

| Outil | Contrôle | Équivalent Symfony |
|---|---|---|
| Spotless | format google-java-format (`./mvnw spotless:apply` pour corriger) | PHP-CS-Fixer |
| Error Prone | bugs classiques détectés à la compilation | PHPStan |
| JaCoCo | au moins 80 % des lignes des packages `domain` couvertes ; rapport dans `target/site/jacoco/` | couverture PHPUnit |

**IDE** : Error Prone a besoin d'accès internes au JDK, ouverts pour Maven dans `.mvn/jvm.config`. Si l'IDE compile lui-même (IntelliJ par défaut), il faut les lui donner aussi : *Settings → Build, Execution, Deployment → Compiler → Shared build process VM options*, y coller le contenu de `.mvn/jvm.config` sur une seule ligne. Autre solution : *Build Tools → Maven → Runner → Delegate IDE build/run actions to Maven*.

## Règles de contribution

**Fichiers de configuration verrouillés pour Claude** (WJ-14). `.claude/settings.json` interdit à Claude Code de modifier : `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/**`, `src/main/resources/application*.yml`, `src/test/resources/application*.yml`, `compose.yaml`, `.env*`, `.gitignore`, `.gitattributes`, `.editorconfig`, `.github/**`, `.claude/settings.json`, `.claude/settings.local.json`. Pour ces fichiers, Claude propose un diff expliqué et c'est le développeur qui l'applique. Le verrou ne s'applique qu'aux sessions Claude Code **lancées depuis ce dossier** (`cd ~/webnet-billetterie && claude`) et couvre les outils d'édition de fichiers, pas les commandes shell : pour celles-ci, c'est une règle de conduite.

**Skill `ticket`** (WJ-15). Envoyer le lien d'un ticket WJ à Claude Code suffit : il clôt le ticket précédent si sa PR est fusionnée, puis déroule le cycle (branche, plan, code, tests, PR, Jira). Voir `.claude/skills/ticket/SKILL.md`.


Une branche par ticket (`feature/WJ-xx-…`), une PR relue par `/ship`, aucune fusion tant que `/ship` ou la CI signalent une erreur. Détails : page « Conventions de travail » sur Confluence.
