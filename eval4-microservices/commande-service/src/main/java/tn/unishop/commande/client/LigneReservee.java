package tn.unishop.commande.client;

import java.math.BigDecimal;

public record LigneReservee(Integer produitId, String nom, BigDecimal prixUnitaire, int quantite) { }
