package fr.webnet.billetterie;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Conteneurs jetables démarrés pour les tests d'intégration.
 *
 * <p>{@code @ServiceConnection} branche automatiquement Spring sur le conteneur (URL, identifiants)
 * : aucune configuration de base de test à écrire à la main. Les images sont figées sur une version
 * majeure pour que les tests ne changent pas de comportement du jour au lendemain.
 */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgresContainer() {
    return new PostgreSQLContainer(DockerImageName.parse("postgres:16-alpine"));
  }

  @Bean
  @ServiceConnection
  RabbitMQContainer rabbitContainer() {
    return new RabbitMQContainer(DockerImageName.parse("rabbitmq:4-management-alpine"));
  }
}
