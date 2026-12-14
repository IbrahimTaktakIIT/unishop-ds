package tn.unishop.orchestrator.delegate;

import org.camunda.bpm.engine.delegate.BpmnError;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;
import tn.unishop.orchestrator.client.CommandeApi;
import tn.unishop.orchestrator.client.CommandeRefuseeException;
import tn.unishop.orchestrator.client.UniShopClient;

/** Tâche « Créer la commande » : un refus métier devient une erreur BPMN, traitée par le processus. */
@Component("creerCommande")
public class CreerCommandeDelegate implements JavaDelegate {

    private final UniShopClient unishop;

    public CreerCommandeDelegate(UniShopClient unishop) { this.unishop = unishop; }

    @Override
    public void execute(DelegateExecution execution) {
        try {
            CommandeApi commande = unishop.creer(
                    (String) execution.getVariable("nom"),
                    (String) execution.getVariable("email"),
                    Variables.entier(execution, "produitId"),
                    Math.toIntExact(Variables.entier(execution, "quantite")));
            execution.setVariable("commandeId", commande.id());
        } catch (CommandeRefuseeException e) {
            execution.setVariable("motifRejet", e.getMessage());
            throw new BpmnError("COMMANDE_REFUSEE", e.getMessage());
        }
    }
}
