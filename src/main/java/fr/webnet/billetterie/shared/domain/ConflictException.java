package fr.webnet.billetterie.shared.domain;

/**
 * La requête entre en conflit avec l'état actuel (ex. place déjà réservée, modification
 * concurrente). Traduite en HTTP 409.
 */
public final class ConflictException extends BusinessException {

  private static final long serialVersionUID = 1L;

  public ConflictException(String message) {
    super(message);
  }
}
