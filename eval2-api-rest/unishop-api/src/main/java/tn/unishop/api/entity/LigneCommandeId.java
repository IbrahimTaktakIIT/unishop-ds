package tn.unishop.api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

/** Clé composée (commande_id, produit_id) du schéma existant. */
@Embeddable
public class LigneCommandeId implements Serializable {

    @Column(name = "commande_id")
    private Integer commandeId;

    @Column(name = "produit_id")
    private Integer produitId;

    @Override
    public boolean equals(Object o) {
        return o instanceof LigneCommandeId autre
                && Objects.equals(commandeId, autre.commandeId)
                && Objects.equals(produitId, autre.produitId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(commandeId, produitId);
    }
}
