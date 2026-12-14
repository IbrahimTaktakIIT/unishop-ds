package tn.unishop.catalogue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.catalogue.dto.ProduitResponse;
import tn.unishop.catalogue.exception.ResourceNotFoundException;
import tn.unishop.catalogue.repository.ProduitRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogueService {

    private final ProduitRepository produits;

    public CatalogueService(ProduitRepository produits) { this.produits = produits; }

    public List<ProduitResponse> rechercher(String q) {
        var trouves = q == null || q.isBlank()
                ? produits.findAllByOrderByNom()
                : produits.findByNomContainingIgnoreCaseOrCategorieContainingIgnoreCaseOrderByNom(q.trim(), q.trim());
        return trouves.stream().map(ProduitResponse::de).toList();
    }

    public ProduitResponse trouver(Integer id) {
        return produits.findById(id).map(ProduitResponse::de)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable : " + id));
    }
}
