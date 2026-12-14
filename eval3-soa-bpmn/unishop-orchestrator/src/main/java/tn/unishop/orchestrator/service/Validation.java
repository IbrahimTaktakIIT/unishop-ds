package tn.unishop.orchestrator.service;

public record Validation(String taskId, String instanceId, Object client, Object produit,
                         Object quantite, Object montant) { }
