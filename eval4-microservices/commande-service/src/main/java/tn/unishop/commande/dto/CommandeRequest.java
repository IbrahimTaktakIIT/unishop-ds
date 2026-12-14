package tn.unishop.commande.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record CommandeRequest(
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 120) String nom,
        @NotBlank(message = "L'e-mail est obligatoire") @Email(message = "E-mail invalide") @Size(max = 180) String email,
        @NotEmpty(message = "La commande doit contenir au moins une ligne") List<@Valid @NotNull Ligne> lignes) {

    public record Ligne(
            @NotNull(message = "produitId est obligatoire") Integer produitId,
            @NotNull(message = "La quantité est obligatoire") @Positive(message = "La quantité doit être supérieure à zéro") Integer quantite) { }
}
