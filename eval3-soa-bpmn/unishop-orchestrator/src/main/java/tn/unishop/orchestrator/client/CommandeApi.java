package tn.unishop.orchestrator.client;

import java.math.BigDecimal;

/** Vue du contrat JSON d'une commande UniShop. */
public record CommandeApi(Integer id, String statut, BigDecimal montantTotal) { }
