package tn.unishop.api.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.unishop.api.dto.CommandeRequest;
import tn.unishop.api.dto.CommandeResponse;
import tn.unishop.api.dto.StatutRequest;
import tn.unishop.api.service.CommandeService;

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
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(creee.id()).toUri();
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
