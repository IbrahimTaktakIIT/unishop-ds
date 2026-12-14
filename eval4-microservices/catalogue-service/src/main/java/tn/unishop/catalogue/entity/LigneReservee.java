package tn.unishop.catalogue.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

@Embeddable
public record LigneReservee(
        @Column(name = "produit_id") Integer produitId,
        @Column(name = "produit_nom") String nom,
        @Column(name = "prix_unitaire") BigDecimal prixUnitaire,
        @Column(name = "quantite") int quantite) { }
