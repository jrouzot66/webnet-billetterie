package fr.webnet.billetterie;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;

/**
 * En dev seulement : Swagger UI et la description OpenAPI sont lisibles sans authentification.
 *
 * <p>Provisoire : tant que la sécurité de l'API n'est pas écrite (epic E2), Spring Security protège
 * tout par défaut. Un {@link WebSecurityCustomizer} retire ces chemins des filtres de sécurité sans
 * remplacer la configuration par défaut, qui continue de protéger le reste de l'API. E2 remplacera
 * cette classe par une vraie chaîne de filtres.
 */
@Configuration(proxyBeanMethods = false)
@Profile("dev")
class SwaggerDevSecurity {

  @Bean
  WebSecurityCustomizer swaggerUiSansAuthentification() {
    return web ->
        web.ignoring()
            .requestMatchers(
                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs.yaml");
  }
}
