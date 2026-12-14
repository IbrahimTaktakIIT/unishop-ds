package tn.unishop.commande.dto;

import jakarta.validation.constraints.NotNull;
import tn.unishop.commande.entity.StatutCommande;

public record StatutRequest(@NotNull(message = "Le statut est obligatoire") StatutCommande statut) { }
