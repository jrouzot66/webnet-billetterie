package fr.webnet.billetterie.shared.domain;

/** La ressource demandée n'existe pas (ex. événement inconnu). Traduite en HTTP 404. */
public final class NotFoundException extends BusinessException {

  private static final long serialVersionUID = 1L;

  public NotFoundException(String message) {
    super(message);
  }
}
