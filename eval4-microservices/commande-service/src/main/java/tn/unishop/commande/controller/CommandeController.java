package tn.unishop.commande.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.unishop.commande.dto.CommandeRequest;
import tn.unishop.commande.dto.CommandeResponse;
import tn.unishop.commande.dto.StatutRequest;
import tn.unishop.commande.service.CommandeService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/commandes")
public class CommandeController {

    private final CommandeService service;

    public CommandeController(CommandeService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CommandeResponse> passer(@Valid @RequestBody CommandeRequest demande) {
        CommandeResponse creee = service.passer(demande);
        // adresse relative : elle reste valable derrière la passerelle, sans révéler le service
        URI location = URI.create("/api/commandes/" + creee.id());
        return ResponseEntity.created(location).body(creee);
    }

    @GetMapping
    public List<CommandeResponse> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public CommandeResponse trouver(@PathVariable Integer id) {
        return service.trouver(id);
    }

    @PatchMapping("/{id}/statut")
    public CommandeResponse changerStatut(@PathVariable Integer id, @Valid @RequestBody StatutRequest demande) {
        return service.changerStatut(id, demande.statut());
    }
}
