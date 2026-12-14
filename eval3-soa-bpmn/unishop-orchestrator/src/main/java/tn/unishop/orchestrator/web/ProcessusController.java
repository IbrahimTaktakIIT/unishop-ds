package tn.unishop.orchestrator.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.unishop.orchestrator.service.EtatCommande;
import tn.unishop.orchestrator.service.ProcessusService;
import tn.unishop.orchestrator.service.Validation;

import java.util.List;

/** Le processus exposé à son tour comme service web. */
@RestController
@RequestMapping("/api/processus")
public class ProcessusController {

    private final ProcessusService service;

    public ProcessusController(ProcessusService service) { this.service = service; }

    /** 202 : le processus est lancé, son résultat se consulte à l'adresse renvoyée dans Location. */
    @PostMapping("/commandes")
    public ResponseEntity<EtatCommande> demarrer(@Valid @RequestBody DemandeCommande demande) {
        EtatCommande etat = service.demarrer(demande.nom(), demande.email(), demande.produitId(), demande.quantite());
        var uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(etat.instanceId()).toUri();
        return ResponseEntity.accepted().location(uri).body(etat);
    }

    @GetMapping("/commandes/{instanceId}")
    public EtatCommande etat(@PathVariable String instanceId) {
        return service.etat(instanceId);
    }

    @GetMapping("/validations")
    public List<Validation> validations() {
        return service.validationsEnAttente();
    }

    @PostMapping("/validations/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void valider(@PathVariable String taskId, @Valid @RequestBody Decision decision) {
        service.valider(taskId, decision.approuvee(), decision.commentaire());
    }
}
