package tn.unishop.orchestrator.service;

import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.history.HistoricProcessInstance;
import org.camunda.bpm.engine.history.HistoricVariableInstance;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pilotage des instances du processus à travers l'API Java du moteur. */
@Service
public class ProcessusService {

    public static final String PROCESSUS = "commandeUniShop";
    public static final String TACHE_VALIDATION = "validerCommande";

    private final RuntimeService runtime;
    private final TaskService tasks;
    private final HistoryService history;

    public ProcessusService(RuntimeService runtime, TaskService tasks, HistoryService history) {
        this.runtime = runtime;
        this.tasks = tasks;
        this.history = history;
    }

    public EtatCommande demarrer(String nom, String email, long produitId, int quantite) {
        var instance = runtime.startProcessInstanceByKey(PROCESSUS,
                Map.of("nom", nom, "email", email, "produitId", produitId, "quantite", quantite));
        return etat(instance.getId());
    }

    public EtatCommande etat(String instanceId) {
        HistoricProcessInstance instance = history.createHistoricProcessInstanceQuery()
                .processInstanceId(instanceId).singleResult();
        if (instance == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Processus introuvable : " + instanceId);
        }
        Map<String, Object> variables = new HashMap<>();
        for (HistoricVariableInstance v : history.createHistoricVariableInstanceQuery()
                .processInstanceId(instanceId).list()) {
            variables.put(v.getName(), v.getValue());
        }
        return new EtatCommande(instanceId, libelle(instance, variables), variables.get("commandeId"),
                variables.get("montant"), variables.get("motifRejet"));
    }

    private String libelle(HistoricProcessInstance instance, Map<String, Object> variables) {
        if (instance.getEndTime() != null) return String.valueOf(variables.get("resultat"));
        if (runtime.createIncidentQuery().processInstanceId(instance.getId()).count() > 0) return "INCIDENT";
        if (tasks.createTaskQuery().processInstanceId(instance.getId()).count() > 0) return "EN_ATTENTE_VALIDATION";
        return "EN_COURS";
    }

    public List<Validation> validationsEnAttente() {
        return tasks.createTaskQuery().processDefinitionKey(PROCESSUS).taskDefinitionKey(TACHE_VALIDATION)
                .orderByTaskCreateTime().asc().list().stream()
                .map(t -> {
                    Map<String, Object> v = runtime.getVariables(t.getProcessInstanceId());
                    return new Validation(t.getId(), t.getProcessInstanceId(), v.get("nom"),
                            v.get("produitNom"), v.get("quantite"), v.get("montant"));
                })
                .toList();
    }

    public void valider(String taskId, boolean approuvee, String commentaire) {
        var tache = tasks.createTaskQuery().taskId(taskId).taskDefinitionKey(TACHE_VALIDATION).singleResult();
        if (tache == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucune validation en attente : " + taskId);
        }
        Map<String, Object> variables = new HashMap<>();
        variables.put("approuvee", approuvee);
        variables.put("commentaire", commentaire);
        tasks.complete(taskId, variables);
    }
}
