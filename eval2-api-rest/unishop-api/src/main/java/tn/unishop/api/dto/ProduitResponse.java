package tn.unishop.api.dto;

import java.math.BigDecimal;

public record ProduitResponse(Integer id, String nom, String description, BigDecimal prix,
                              String categorie, int stock) { }
