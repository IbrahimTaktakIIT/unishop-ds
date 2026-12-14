package tn.unishop.orchestrator.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Notification de confirmation (simulée : écrite dans le journal). */
@Component("notifierClient")
public class NotifierClientDelegate implements JavaDelegate {

    private static final Logger LOG = LoggerFactory.getLogger(NotifierClientDelegate.class);

    @Override
    public void execute(DelegateExecution execution) {
        String message = "Commande n° " + execution.getVariable("commandeId") + " confirmée";
        execution.setVariable("resultat", "CONFIRMEE");
        execution.setVariable("notification", message);
        LOG.info("Notification à {} : {}", execution.getVariable("email"), message);
    }
}
