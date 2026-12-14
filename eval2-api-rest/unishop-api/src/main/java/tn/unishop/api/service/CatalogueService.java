package tn.unishop.api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.api.dto.ProduitResponse;
import tn.unishop.api.entity.Produit;
import tn.unishop.api.exception.ResourceNotFoundException;
import tn.unishop.api.mapper.ProduitMapper;
import tn.unishop.api.repository.ProduitRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogueService {

    private final ProduitRepository produits;
    private final ProduitMapper mapper;

    public CatalogueService(ProduitRepository produits, ProduitMapper mapper) {
        this.produits = produits;
        this.mapper = mapper;
    }

    /** Catalogue complet, ou recherche par nom / catégorie si un terme est donné. */
    public List<ProduitResponse> rechercher(String terme) {
        List<Produit> resultat;
        if (terme == null || terme.isBlank()) {
            resultat = produits.findAllByOrderByNom();
        } else {
            String t = terme.trim();
            resultat = produits.findByNomContainingIgnoreCaseOrCategorieContainingIgnoreCaseOrderByNom(t, t);
        }
        return resultat.stream().map(mapper::toResponse).toList();
    }

    public ProduitResponse trouver(Integer id) {
        return produits.findById(id).map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable : " + id));
    }
}
