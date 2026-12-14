package tn.unishop.commande.entity;

public enum StatutCommande {
    EN_ATTENTE, CONFIRMEE, ANNULEE;

    public boolean peutPasserA(StatutCommande cible) {
        return switch (this) {
            case EN_ATTENTE -> cible == CONFIRMEE || cible == ANNULEE;
            case CONFIRMEE -> cible == ANNULEE;
            case ANNULEE -> false;
        };
    }
}
