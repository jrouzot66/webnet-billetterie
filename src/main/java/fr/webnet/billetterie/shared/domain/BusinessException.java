package fr.webnet.billetterie.shared.domain;

/**
 * Erreur métier attendue : la requête est comprise, mais les règles du domaine la refusent.
 *
 * <p>Classe scellée ({@code sealed}) : seules les trois sous-classes ci-dessous existent, et
 * ApiExceptionHandler sait traduire chacune en statut HTTP. Le domaine reste en Java pur : c'est la
 * couche web qui décide du statut, pas l'exception (≈ exceptions métier Symfony traduites par un
 * ErrorListener).
 */
public abstract sealed class BusinessException extends RuntimeException
    permits NotFoundException, ConflictException, BusinessRuleViolationException {

  private static final long serialVersionUID = 1L;

  protected BusinessException(String message) {
    super(message);
  }
}
