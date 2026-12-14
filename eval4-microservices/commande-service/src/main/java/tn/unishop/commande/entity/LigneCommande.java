package tn.unishop.commande.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/** Le nom et le prix sont copiés au moment de l'achat : la commande se lit sans le catalogue. */
@Embeddable
public record LigneCommande(
        @Column(name = "produit_id") Integer produitId,
        @Column(name = "produit_nom") String produit,
        @Column(name = "quantite") int quantite,
        @Column(name = "prix_unitaire") BigDecimal prixUnitaire) {

    public BigDecimal sousTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }
}
