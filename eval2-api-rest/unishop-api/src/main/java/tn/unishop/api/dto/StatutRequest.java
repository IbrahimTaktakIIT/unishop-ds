package tn.unishop.api.dto;

import jakarta.validation.constraints.NotNull;
import tn.unishop.api.entity.StatutCommande;

public record StatutRequest(@NotNull(message = "Le statut est obligatoire") StatutCommande statut) { }
