package tn.unishop.catalogue.dto;

import tn.unishop.catalogue.entity.Produit;

import java.math.BigDecimal;

/** Même contrat JSON que l'API de l'évaluation 2. */
public record ProduitResponse(Integer id, String nom, String description, BigDecimal prix,
                              String categorie, int stock) {

    public static ProduitResponse de(Produit p) {
        return new ProduitResponse(p.getId(), p.getNom(), p.getDescription(), p.getPrix(), p.getCategorie(), p.getStock());
    }
}
