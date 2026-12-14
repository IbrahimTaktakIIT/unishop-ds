package tn.unishop.api.dto;

import tn.unishop.api.entity.StatutCommande;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CommandeResponse(Integer id, LocalDateTime dateCommande, StatutCommande statut,
                               String client, String email, List<Ligne> lignes, BigDecimal montantTotal) {

    public record Ligne(Integer produitId, String produit, int quantite, BigDecimal prixUnitaire,
                        BigDecimal sousTotal) { }
}
