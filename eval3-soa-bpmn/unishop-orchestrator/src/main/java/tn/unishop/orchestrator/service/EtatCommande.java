package tn.unishop.orchestrator.service;

/** etat : EN_COURS, EN_ATTENTE_VALIDATION, INCIDENT, CONFIRMEE ou REJETEE. */
public record EtatCommande(String instanceId, String etat, Object commandeId, Object montant, Object motifRejet) { }
