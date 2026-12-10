package fr.webnet.billetterie;

import org.springframework.boot.SpringApplication;

/**
 * Lancée par {@code ./mvnw spring-boot:test-run} : l'application avec des conteneurs jetables
 * (Testcontainers) au lieu des services de compose.yaml.
 */
public class TestBilletterieApplication {

  public static void main(String[] args) {
    // Profil "test" (application-test.yml) : Docker Compose coupé, pas de Mailpit attendu,
    // Postgres et RabbitMQ fournis par TestcontainersConfiguration.
    SpringApplication.from(BilletterieApplication::main)
        .with(TestcontainersConfiguration.class)
        .withAdditionalProfiles("test")
        .run(args);
  }
}
