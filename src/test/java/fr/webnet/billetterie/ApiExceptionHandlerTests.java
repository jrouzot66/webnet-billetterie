package fr.webnet.billetterie;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.webnet.billetterie.shared.domain.BusinessRuleViolationException;
import fr.webnet.billetterie.shared.domain.ConflictException;
import fr.webnet.billetterie.shared.domain.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Vérifie le format ProblemDetail de toutes les erreurs de l'API.
 *
 * <p>{@code @WebMvcTest} ne démarre que la couche web (contrôleurs, advices, JSON) : ni base, ni
 * Docker (≈ un WebTestCase Symfony sans base de données). Les filtres de sécurité sont coupés
 * ({@code addFilters = false}) : on teste ici le format des erreurs, pas l'authentification.
 */
@WebMvcTest(controllers = ApiExceptionHandlerTests.DemoController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiExceptionHandlerTests.DemoController.class)
class ApiExceptionHandlerTests {

  @Autowired MockMvc mvc;

  @Test
  void uneRessourceMetierInexistanteRenvoieUnProblemDetail404Complet() throws Exception {
    mvc.perform(get("/demo/evenements/42"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.type").value("urn:problem-type:billetterie:introuvable"))
        .andExpect(jsonPath("$.title").value("Not Found"))
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.detail").value("Événement 42 introuvable"))
        .andExpect(jsonPath("$.instance").value("/demo/evenements/42"));
  }

  @Test
  void uneRouteInconnueRenvoieAussiUnProblemDetail404() throws Exception {
    mvc.perform(get("/route/qui/n/existe/pas"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.instance").value("/route/qui/n/existe/pas"));
  }

  @Test
  void unConflitRenvoie409() throws Exception {
    mvc.perform(get("/demo/conflit"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.type").value("urn:problem-type:billetterie:conflit"))
        .andExpect(jsonPath("$.detail").value("Place déjà réservée"));
  }

  @Test
  void uneRegleMetierVioleeRenvoie422() throws Exception {
    mvc.perform(get("/demo/regle"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.type").value("urn:problem-type:billetterie:regle-metier"))
        .andExpect(jsonPath("$.detail").value("Événement déjà passé"));
  }

  @Test
  void unCorpsInvalideRenvoie400AvecLesChampsEnErreur() throws Exception {
    mvc.perform(
            post("/demo/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nom\": \"\", \"places\": 0}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.type").value("urn:problem-type:billetterie:validation"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.instance").value("/demo/reservations"))
        .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("nom", "places")));
  }

  @Test
  void unJsonIllisibleRenvoie400() throws Exception {
    mvc.perform(
            post("/demo/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{pas du json"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
  }

  /** Corps de requête de démonstration. */
  record DemandeDeReservation(@NotBlank String nom, @Min(1) int places) {}

  /**
   * Contrôleur de démonstration, visible seulement dans ce test. Spring écarte les classes
   * imbriquées dans une classe de test du scan des composants (les autres tests ne le voient donc
   * pas) : il faut l'importer explicitement avec {@code @Import}.
   */
  @RestController
  static class DemoController {

    @GetMapping("/demo/evenements/{id}")
    String evenement(@PathVariable long id) {
      throw new NotFoundException("Événement " + id + " introuvable");
    }

    @GetMapping("/demo/conflit")
    String conflit() {
      throw new ConflictException("Place déjà réservée");
    }

    @GetMapping("/demo/regle")
    String regle() {
      throw new BusinessRuleViolationException("Événement déjà passé");
    }

    @PostMapping("/demo/reservations")
    String reserver(@Valid @RequestBody DemandeDeReservation demande) {
      return "ok";
    }
  }
}
