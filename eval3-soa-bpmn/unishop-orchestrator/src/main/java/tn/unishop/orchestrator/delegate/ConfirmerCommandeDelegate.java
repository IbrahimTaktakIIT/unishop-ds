package tn.unishop.orchestrator.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;
import tn.unishop.orchestrator.client.UniShopClient;

/** Tâche « Confirmer la commande ». */
@Component("confirmerCommande")
public class ConfirmerCommandeDelegate implements JavaDelegate {

    private final UniShopClient unishop;

    public ConfirmerCommandeDelegate(UniShopClient unishop) { this.unishop = unishop; }

    @Override
    public void execute(DelegateExecution execution) {
        var commande = unishop.confirmer(Variables.entier(execution, "commandeId"));
        execution.setVariable("statutCommande", commande.statut());
    }
}
