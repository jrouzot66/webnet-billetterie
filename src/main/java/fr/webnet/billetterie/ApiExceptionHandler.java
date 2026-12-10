package fr.webnet.billetterie;

import fr.webnet.billetterie.shared.domain.BusinessException;
import fr.webnet.billetterie.shared.domain.BusinessRuleViolationException;
import fr.webnet.billetterie.shared.domain.ConflictException;
import fr.webnet.billetterie.shared.domain.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Transforme toutes les erreurs de l'API en ProblemDetail (RFC 9457) : un seul format JSON, {@code
 * application/problem+json}, avec {@code type}, {@code title}, {@code status}, {@code detail} et
 * {@code instance}.
 *
 * <p>≈ un ErrorListener Symfony + le normalizer de FlattenException. {@code @RestControllerAdvice}
 * s'applique à tous les contrôleurs ; chaque {@code @ExceptionHandler} traite un type d'exception.
 *
 * <p>Hériter de {@link ResponseEntityExceptionHandler} apporte la traduction des erreurs propres à
 * Spring MVC (route inconnue → 404, méthode non permise → 405, JSON illisible → 400…). On surcharge
 * seulement la validation, pour lister les champs fautifs.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  /**
   * Préfixe des {@code type} de nos erreurs. La RFC demande un URI qui identifie le genre de
   * problème ; une URN convient et ne promet pas de page web derrière. Les erreurs propres à Spring
   * MVC gardent le type par défaut {@code about:blank}, que Spring n'écrit pas dans le JSON.
   */
  private static final String TYPE_PREFIX = "urn:problem-type:billetterie:";

  /** Erreurs métier du domaine : le statut dépend du type d'exception. */
  @ExceptionHandler(BusinessException.class)
  ProblemDetail handleBusiness(BusinessException ex, HttpServletRequest request) {
    // switch sur une classe scellée : le compilateur vérifie que tous les cas sont traités.
    HttpStatus status =
        switch (ex) {
          case NotFoundException e -> HttpStatus.NOT_FOUND;
          case ConflictException e -> HttpStatus.CONFLICT;
          case BusinessRuleViolationException e -> HttpStatus.UNPROCESSABLE_CONTENT;
        };
    String type =
        switch (ex) {
          case NotFoundException e -> "introuvable";
          case ConflictException e -> "conflit";
          case BusinessRuleViolationException e -> "regle-metier";
        };
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
    problem.setType(URI.create(TYPE_PREFIX + type));
    problem.setInstance(URI.create(request.getRequestURI()));
    return problem;
  }

  /**
   * Corps de requête invalide ({@code @Valid}) : 400, avec la liste des champs en erreur dans la
   * propriété {@code errors}.
   */
  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(status, "La requête contient des champs invalides.");
    problem.setType(URI.create(TYPE_PREFIX + "validation"));
    List<Map<String, String>> errors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(error ->
                Map.of(
                    "field",
                    error.getField(),
                    "message",
                    String.valueOf(error.getDefaultMessage())))
            .toList();
    problem.setProperty("errors", errors);
    return handleExceptionInternal(ex, problem, headers, status, request);
  }

  /**
   * Renseigne {@code instance} (le chemin appelé) sur toutes les réponses d'erreur de Spring MVC.
   */
  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    // Le ProblemDetail des erreurs Spring MVC n'est construit que dans super : on le complète
    // après.
    ResponseEntity<Object> response =
        super.handleExceptionInternal(ex, body, headers, status, request);
    if (response != null
        && response.getBody() instanceof ProblemDetail problem
        && problem.getInstance() == null
        && request instanceof ServletWebRequest servletRequest) {
      problem.setInstance(URI.create(servletRequest.getRequest().getRequestURI()));
    }
    return response;
  }
}
