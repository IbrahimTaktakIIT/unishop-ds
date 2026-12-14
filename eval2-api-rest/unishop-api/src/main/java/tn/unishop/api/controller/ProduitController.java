package tn.unishop.api.controller;

import org.springframework.web.bind.annotation.*;
import tn.unishop.api.dto.ProduitResponse;
import tn.unishop.api.service.CatalogueService;

import java.util.List;

@RestController
@RequestMapping("/api/produits")
public class ProduitController {

    private final CatalogueService catalogue;

    public ProduitController(CatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping
    public List<ProduitResponse> rechercher(@RequestParam(required = false) String q) {
        return catalogue.rechercher(q);
    }

    @GetMapping("/{id}")
    public ProduitResponse trouver(@PathVariable Integer id) {
        return catalogue.trouver(id);
    }
}
