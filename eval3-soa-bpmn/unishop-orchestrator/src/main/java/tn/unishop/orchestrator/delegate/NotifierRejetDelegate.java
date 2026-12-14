package tn.unishop.orchestrator.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Notification de rejet, quelle qu'en soit l'origine (contrôle, valideur, refus de l'API). */
@Component("notifierRejet")
public class NotifierRejetDelegate implements JavaDelegate {

    private static final Logger LOG = LoggerFactory.getLogger(NotifierRejetDelegate.class);

    @Override
    public void execute(DelegateExecution execution) {
        String motif = (String) execution.getVariable("motifRejet");
        if (motif == null) {
            String commentaire = (String) execution.getVariable("commentaire");
            motif = "Refusée par le valideur" + (commentaire == null || commentaire.isBlank() ? "" : " : " + commentaire);
            execution.setVariable("motifRejet", motif);
        }
        execution.setVariable("resultat", "REJETEE");
        LOG.info("Notification à {} : commande rejetée ({})", execution.getVariable("email"), motif);
    }
}
