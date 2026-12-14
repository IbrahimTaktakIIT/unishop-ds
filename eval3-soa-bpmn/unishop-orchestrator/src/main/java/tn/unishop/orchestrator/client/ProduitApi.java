package tn.unishop.orchestrator.client;

import java.math.BigDecimal;

/** Vue du contrat JSON de GET /api/produits/{id} : seuls les champs utiles au processus. */
public record ProduitApi(Integer id, String nom, BigDecimal prix, int stock) { }
