package tn.unishop.catalogue.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record ReservationRequest(@NotEmpty List<@Valid @NotNull Ligne> lignes) {
    public record Ligne(@NotNull Integer produitId, @NotNull @Positive Integer quantite) { }
}
