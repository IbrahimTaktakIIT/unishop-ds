package tn.unishop.orchestrator.web;

import jakarta.validation.constraints.NotNull;

public record Decision(@NotNull Boolean approuvee, String commentaire) { }
