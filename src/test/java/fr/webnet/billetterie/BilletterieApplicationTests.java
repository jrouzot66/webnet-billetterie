package fr.webnet.billetterie;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

/**
 * Démarre toute l'application contre des conteneurs Postgres et RabbitMQ jetables.
 * {@code @ActiveProfiles("test")} charge application-test.yml (≈ APP_ENV=test).
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@ActiveProfiles("test")
class BilletterieApplicationTests {

  @Autowired Environment environment;

  @Autowired BilletterieProperties properties;

  @Test
  void contextLoads() {}

  @Test
  void utiliseLeProfilTestEtPasLeProfilDev() {
    assertThat(environment.getActiveProfiles()).containsExactly("test");
  }

  @Test
  void lesReglagesMetierSontLusEtSurchargesParLeProfilTest() {
    // 2s vient de application-test.yml, qui surcharge les 10m de application.yml
    assertThat(properties.holdDuration()).isEqualTo(Duration.ofSeconds(2));
    // non surchargé : la valeur commune s'applique
    assertThat(properties.mail().from()).isEqualTo("billetterie@webnet.local");
  }
}
