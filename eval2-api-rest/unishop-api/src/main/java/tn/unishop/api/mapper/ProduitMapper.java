package tn.unishop.api.mapper;

import org.springframework.stereotype.Component;
import tn.unishop.api.dto.ProduitResponse;
import tn.unishop.api.entity.Produit;

@Component
public class ProduitMapper {

    public ProduitResponse toResponse(Produit p) {
        return new ProduitResponse(p.getId(), p.getNom(), p.getDescription(), p.getPrix(), p.getCategorie(), p.getStock());
    }
}
