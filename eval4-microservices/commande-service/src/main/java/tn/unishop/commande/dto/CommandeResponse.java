package tn.unishop.commande.dto;

import tn.unishop.commande.entity.Commande;
import tn.unishop.commande.entity.StatutCommande;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Même contrat JSON que l'API de l'évaluation 2. */
public record CommandeResponse(Integer id, LocalDateTime dateCommande, StatutCommande statut,
                               String client, String email, List<Ligne> lignes, BigDecimal montantTotal) {

    public record Ligne(Integer produitId, String produit, int quantite, BigDecimal prixUnitaire,
                        BigDecimal sousTotal) { }

    public static CommandeResponse de(Commande c) {
        var lignes = c.getLignes().stream()
                .map(l -> new Ligne(l.produitId(), l.produit(), l.quantite(), l.prixUnitaire(), l.sousTotal()))
                .toList();
        return new CommandeResponse(c.getId(), c.getDateCommande(), c.getStatut(),
                c.getClient().getNom(), c.getClient().getEmail(), lignes, c.getMontantTotal());
    }
}
