package tn.unishop.orchestrator.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DemandeCommande(@NotBlank String nom, @NotBlank @Email String email,
                              @NotNull @Positive Long produitId, @NotNull @Positive Integer quantite) { }
