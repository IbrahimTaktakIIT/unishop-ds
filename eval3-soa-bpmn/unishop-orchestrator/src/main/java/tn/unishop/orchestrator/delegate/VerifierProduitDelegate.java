package tn.unishop.orchestrator.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.unishop.orchestrator.client.UniShopClient;

import java.math.BigDecimal;

/** Tâche « Vérifier le produit » : prépare les variables lues par les passerelles. */
@Component("verifierProduit")
public class VerifierProduitDelegate implements JavaDelegate {

    private final UniShopClient unishop;
    private final double seuil;

    public VerifierProduitDelegate(UniShopClient unishop, @Value("${unishop.seuil-validation}") double seuil) {
        this.unishop = unishop;
        this.seuil = seuil;
    }

    @Override
    public void execute(DelegateExecution execution) {
        long produitId = Variables.entier(execution, "produitId");
        long quantite = Variables.entier(execution, "quantite");
        var produit = unishop.produit(produitId);

        String motif = null;
        if (produit.isEmpty()) {
            motif = "Produit introuvable : " + produitId;
        } else if (quantite < 1) {
            motif = "La quantité doit être supérieure à zéro";
        } else if (produit.get().stock() < quantite) {
            motif = "Stock insuffisant pour " + produit.get().nom() + " (disponible : " + produit.get().stock() + ")";
        }

        execution.setVariable("produitDisponible", motif == null);
        if (motif != null) {
            execution.setVariable("motifRejet", motif);
            return;
        }
        BigDecimal montant = produit.get().prix().multiply(BigDecimal.valueOf(quantite));
        execution.setVariable("produitNom", produit.get().nom());
        execution.setVariable("montant", montant.doubleValue());
        execution.setVariable("seuilValidation", seuil);
        execution.setVariable("resume", "Client " + execution.getVariable("nom") + " : " + quantite + " x "
                + produit.get().nom() + ", montant " + montant.toPlainString() + " DT");
    }
}
