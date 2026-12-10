package fr.webnet.billetterie;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import fr.webnet.billetterie.shared.domain.BusinessRuleViolationException;
import fr.webnet.billetterie.shared.domain.ConflictException;
import fr.webnet.billetterie.shared.domain.NotFoundException;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

  @Test
  void uneErreurInattendueRenvoieUn500SansLeMessageInterne() throws Exception {
    mvc.perform(get("/demo/panne"))
        .andExpect(status().isInternalServerError())
        .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.type").value("urn:problem-type:billetterie:erreur-interne"))
        .andExpect(jsonPath("$.instance").value("/demo/panne"))
        .andExpect(content().string(not(containsString("mot_de_passe"))));
  }

  @Test
  void unRefusDeSecuriteNEstPasTransformeEn500() {
    // Relancé tel quel : dans l'application, les filtres de Spring Security en font un 403.
    assertThatThrownBy(() -> mvc.perform(get("/demo/interdit")))
        .rootCause()
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void unCorpsInvalideAvecUnParametreContraintRenvoieAussiLesChamps() throws Exception {
    // @PathVariable @Positive fait valider toute la méthode : l'erreur arrive par une autre
    // exception, qui doit donner le même format.
    mvc.perform(
            put("/demo/evenements/-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nom\": \"\", \"places\": 2}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.type").value("urn:problem-type:billetterie:validation"))
        .andExpect(jsonPath("$.instance").value("/demo/evenements/-1"))
        .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("id", "nom")));
  }

  @Test
  void uneContrainteSurLObjetEntierApparaitDansLesErreurs() throws Exception {
    mvc.perform(
            post("/demo/periodes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"debut\": 5, \"fin\": 2}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors", hasSize(1)))
        .andExpect(jsonPath("$.errors[0].field").doesNotExist())
        .andExpect(jsonPath("$.errors[0].message").value("la fin précède le début"));
  }

  /** Corps de requête de démonstration. */
  record DemandeDeReservation(@NotBlank String nom, @Min(1) int places) {}

  /** Contrainte sur l'objet entier : elle compare deux champs. */
  @Target(ElementType.TYPE)
  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = PeriodeCoherente.Validateur.class)
  @interface PeriodeCoherente {
    String message() default "la fin précède le début";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Vérifie que la fin ne précède pas le début. */
    class Validateur implements ConstraintValidator<PeriodeCoherente, Periode> {
      @Override
      public boolean isValid(Periode periode, ConstraintValidatorContext context) {
        return periode.fin() >= periode.debut();
      }
    }
  }

  /** Corps de démonstration avec une contrainte sur l'objet entier. */
  @PeriodeCoherente
  record Periode(int debut, int fin) {}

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

    @PutMapping("/demo/evenements/{id}")
    String modifier(@PathVariable @Positive long id, @Valid @RequestBody DemandeDeReservation d) {
      return "ok";
    }

    @PostMapping("/demo/periodes")
    String periode(@Valid @RequestBody Periode periode) {
      return "ok";
    }

    @GetMapping("/demo/panne")
    String panne() {
      throw new IllegalStateException("connexion refusée pour mot_de_passe=secret");
    }

    @GetMapping("/demo/interdit")
    String interdit() {
      throw new AccessDeniedException("réservé aux organisateurs");
    }
  }
}
