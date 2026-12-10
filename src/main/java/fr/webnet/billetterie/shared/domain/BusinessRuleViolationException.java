package fr.webnet.billetterie.shared.domain;

/**
 * La requête est bien formée mais viole une règle métier (ex. réserver pour un événement passé).
 * Traduite en HTTP 422.
 */
public final class BusinessRuleViolationException extends BusinessException {

  private static final long serialVersionUID = 1L;

  public BusinessRuleViolationException(String message) {
    super(message);
  }
}
