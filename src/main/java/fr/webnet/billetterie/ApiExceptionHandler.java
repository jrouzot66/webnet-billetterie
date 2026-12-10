package fr.webnet.billetterie;

import fr.webnet.billetterie.shared.domain.BusinessException;
import fr.webnet.billetterie.shared.domain.BusinessRuleViolationException;
import fr.webnet.billetterie.shared.domain.ConflictException;
import fr.webnet.billetterie.shared.domain.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Transforme toutes les erreurs de l'API en ProblemDetail (RFC 9457) : un seul format JSON, {@code
 * application/problem+json}, avec {@code type}, {@code title}, {@code status}, {@code detail} et
 * {@code instance}.
 *
 * <p>≈ un ErrorListener Symfony + le normalizer de FlattenException. {@code @RestControllerAdvice}
 * s'applique à tous les contrôleurs ; chaque {@code @ExceptionHandler} traite un type d'exception,
 * et Spring choisit le plus précis.
 *
 * <p>Hériter de {@link ResponseEntityExceptionHandler} apporte la traduction des erreurs propres à
 * Spring MVC (route inconnue → 404, méthode non permise → 405, JSON illisible → 400…). On surcharge
 * la validation, pour lister les champs fautifs, et on ajoute un cas par défaut pour les erreurs
 * inattendues (500).
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

  /**
   * Préfixe des {@code type} de nos erreurs. La RFC demande un URI qui identifie le genre de
   * problème ; une URN convient et ne promet pas de page web derrière. Les erreurs propres à Spring
   * MVC gardent le type par défaut {@code about:blank}, que Spring n'écrit pas dans le JSON.
   */
  private static final String TYPE_PREFIX = "urn:problem-type:billetterie:";

  private static final String DETAIL_VALIDATION = "La requête contient des champs invalides.";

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
   * Toute autre erreur : 500, sans le message interne (qui peut révéler du SQL, des chemins ou des
   * données). Le détail complet part dans les logs.
   *
   * <p>Trois cas sont relancés tels quels, pour garder leur propre statut : les refus de Spring
   * Security (401 / 403, traités par ses filtres) et les exceptions annotées
   * {@code @ResponseStatus}.
   */
  @ExceptionHandler(Exception.class)
  ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) throws Exception {
    if (ex instanceof AccessDeniedException
        || ex instanceof AuthenticationException
        || AnnotatedElementUtils.hasAnnotation(ex.getClass(), ResponseStatus.class)) {
      throw ex;
    }
    LOG.error("Erreur inattendue sur {} {}", request.getMethod(), request.getRequestURI(), ex);
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.");
    problem.setType(URI.create(TYPE_PREFIX + "erreur-interne"));
    problem.setInstance(URI.create(request.getRequestURI()));
    return problem;
  }

  /**
   * Corps de requête invalide ({@code @Valid @RequestBody}) : 400, avec les erreurs dans la
   * propriété {@code errors}.
   */
  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    return handleExceptionInternal(
        ex,
        validationProblem(status, objectErrors(ex.getBindingResult())),
        headers,
        status,
        request);
  }

  /**
   * Même chose quand Spring valide la méthode entière : c'est le cas dès qu'un paramètre porte
   * lui-même une contrainte (ex. {@code @PathVariable @Positive long id}). Les erreurs du corps
   * arrivent alors par cette exception, et non par {@link MethodArgumentNotValidException}.
   */
  @Override
  protected ResponseEntity<Object> handleHandlerMethodValidationException(
      HandlerMethodValidationException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<Map<String, String>> errors =
        ex.getParameterValidationResults().stream()
            .flatMap(ApiExceptionHandler::parameterErrors)
            .toList();
    return handleExceptionInternal(ex, validationProblem(status, errors), headers, status, request);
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

  private static ProblemDetail validationProblem(
      HttpStatusCode status, List<Map<String, String>> errors) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, DETAIL_VALIDATION);
    problem.setType(URI.create(TYPE_PREFIX + "validation"));
    problem.setProperty("errors", errors);
    return problem;
  }

  /**
   * Toutes les erreurs d'un objet validé : celles d'un champ ({@code field} = nom du champ) et
   * celles de l'objet entier, comme une contrainte qui compare deux champs (sans {@code field}).
   */
  private static List<Map<String, String>> objectErrors(Errors errors) {
    return errors.getAllErrors().stream()
        .map(error ->
            error instanceof FieldError fieldError
                ? error(fieldError.getField(), fieldError)
                : error(null, error))
        .toList();
  }

  /** Erreurs d'un paramètre : le corps validé, ou un paramètre simple (nom du paramètre). */
  private static Stream<Map<String, String>> parameterErrors(ParameterValidationResult result) {
    if (result instanceof ParameterErrors bodyErrors) {
      return objectErrors(bodyErrors).stream();
    }
    String parameter = result.getMethodParameter().getParameterName();
    return result.getResolvableErrors().stream().map(error -> error(parameter, error));
  }

  private static Map<String, String> error(String field, MessageSourceResolvable error) {
    Map<String, String> map = new LinkedHashMap<>();
    if (field != null) {
      map.put("field", field);
    }
    map.put("message", String.valueOf(error.getDefaultMessage()));
    return map;
  }
}
