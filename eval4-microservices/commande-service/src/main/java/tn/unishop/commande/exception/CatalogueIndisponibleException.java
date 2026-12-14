package tn.unishop.commande.exception;

public class CatalogueIndisponibleException extends RuntimeException {
    public CatalogueIndisponibleException(Throwable cause) {
        super("Service catalogue indisponible, veuillez réessayer", cause);
    }
}
