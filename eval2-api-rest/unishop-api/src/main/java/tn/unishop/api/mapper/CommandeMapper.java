package tn.unishop.api.mapper;

import org.springframework.stereotype.Component;
import tn.unishop.api.dto.CommandeResponse;
import tn.unishop.api.entity.Commande;

@Component
public class CommandeMapper {

    public CommandeResponse toResponse(Commande c) {
        var lignes = c.getLignes().stream()
                .map(l -> new CommandeResponse.Ligne(l.getProduit().getId(), l.getProduit().getNom(),
                        l.getQuantite(), l.getPrixUnitaire(), l.sousTotal()))
                .toList();
        return new CommandeResponse(c.getId(), c.getDateCommande(), c.getStatut(),
                c.getClient().getNom(), c.getClient().getEmail(), lignes, c.getMontantTotal());
    }
}
