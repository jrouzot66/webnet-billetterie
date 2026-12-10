package fr.webnet.billetterie;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** Point d'entrée de l'application (≈ Kernel + public/index.php de Symfony). */
@SpringBootApplication
// Enregistre automatiquement les classes @ConfigurationProperties du projet,
// comme BilletterieProperties.
@ConfigurationPropertiesScan
public class BilletterieApplication {

  public static void main(String[] args) {
    SpringApplication.run(BilletterieApplication.class, args);
  }
}
