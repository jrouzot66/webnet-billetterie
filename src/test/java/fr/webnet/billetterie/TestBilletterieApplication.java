package fr.webnet.billetterie;

import org.springframework.boot.SpringApplication;

/**
 * Lancée par {@code ./mvnw spring-boot:test-run} : l'application avec des conteneurs jetables
 * (Testcontainers) au lieu des services de compose.yaml.
 */
public class TestBilletterieApplication {

	public static void main(String[] args) {
		// Le support Docker Compose ne se coupe tout seul que sous JUnit : ici on le coupe à la main,
		// sinon compose.yaml et Testcontainers fourniraient chacun une connexion à Postgres et RabbitMQ.
		System.setProperty("spring.docker.compose.enabled", "false");
		SpringApplication.from(BilletterieApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
