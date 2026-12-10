package fr.webnet.billetterie;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Swagger UI et la description OpenAPI n'existent qu'en profil dev : en test (et en production) ces
 * adresses répondent 404. Le cas dev est vérifié en lançant l'application (voir la PR).
 *
 * <p>{@code @WithMockUser} : un utilisateur connecté fictif, pour que la réponse vienne de
 * l'application et pas du refus d'authentification (401) de Spring Security.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser
class SwaggerProfileTests {

  @Autowired MockMvc mvc;

  @Test
  void swaggerUiEstAbsentEnTest() throws Exception {
    mvc.perform(get("/swagger-ui.html")).andExpect(status().isNotFound());
  }

  @Test
  void laDescriptionOpenApiEstAbsenteEnTest() throws Exception {
    mvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
  }
}
