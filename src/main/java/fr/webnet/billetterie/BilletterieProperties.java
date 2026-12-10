package fr.webnet.billetterie;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Réglages métier lus sous la clé {@code billetterie:} des fichiers application*.yml.
 *
 * <p>Équivalent Symfony : des paramètres de {@code services.yaml} injectés dans un service, mais
 * ici typés (un {@link Duration}, pas une chaîne) et validés au démarrage : une valeur absente ou
 * invalide empêche l'application de démarrer au lieu de casser plus tard.
 *
 * <p>Un {@code record} Java est une classe immuable dont les champs sont déclarés entre parenthèses
 * : Spring remplit le constructeur avec les valeurs de la configuration.
 *
 * @param holdDuration durée de blocage des places réservées sans paiement
 * @param mail réglages des emails envoyés aux clients
 */
@Validated
@ConfigurationProperties(prefix = "billetterie")
public record BilletterieProperties(@NotNull Duration holdDuration, @NotNull @Valid Mail mail) {

  public BilletterieProperties {
    if (holdDuration != null && (holdDuration.isZero() || holdDuration.isNegative())) {
      throw new IllegalArgumentException(
          "billetterie.hold-duration doit être positive : " + holdDuration);
    }
  }

  /**
   * Réglages des emails envoyés par l'application.
   *
   * @param from adresse d'expéditeur des emails
   */
  public record Mail(@NotBlank @Email String from) {}
}
