package tn.unishop.orchestrator.client;

/** Refus métier renvoyé par l'API (400, 404, 422) : réessayer ne servirait à rien. */
public class CommandeRefuseeException extends RuntimeException {
    public CommandeRefuseeException(String message) { super(message); }
}
