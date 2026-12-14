package tn.unishop.api.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.unishop.api.dto.CommandeRequest;
import tn.unishop.api.entity.*;
import tn.unishop.api.exception.StockInsuffisantException;
import tn.unishop.api.exception.TransitionInterditeException;
import tn.unishop.api.mapper.CommandeMapper;
import tn.unishop.api.repository.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Règles métier testées sans base de données ni serveur : bénéfice direct du refactoring. */
class CommandeServiceTest {

    private final CommandeRepository commandes = mock(CommandeRepository.class);
    private final ClientRepository clients = mock(ClientRepository.class);
    private final ProduitRepository produits = mock(ProduitRepository.class);
    private final CommandeService service = new CommandeService(commandes, clients, produits, new CommandeMapper());

    private final Produit souris = new Produit(2, "Souris", "", new BigDecimal("49.90"), "Accessoires", 10);

    @BeforeEach
    void preparer() {
        when(produits.verrouiller(2)).thenReturn(Optional.of(souris));
        when(clients.save(any())).thenAnswer(i -> i.getArgument(0));
        when(commandes.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private CommandeRequest demande(int... quantites) {
        var lignes = java.util.Arrays.stream(quantites).mapToObj(q -> new CommandeRequest.Ligne(2, q)).toList();
        return new CommandeRequest("Test", "test@example.com", lignes);
    }

    @Test
    void passerUneCommandeDecrementeLeStockEtCalculeLeTotal() {
        var reponse = service.passer(demande(3));

        assertEquals(7, souris.getStock());
        assertEquals(new BigDecimal("149.70"), reponse.montantTotal());
        assertEquals(StatutCommande.EN_ATTENTE, reponse.statut());
    }

    @Test
    void deuxLignesDuMemeProduitSontRegroupees() {
        var reponse = service.passer(demande(2, 3));

        assertEquals(1, reponse.lignes().size());
        assertEquals(5, reponse.lignes().get(0).quantite());
    }

    @Test
    void stockInsuffisantRefuseLaCommande() {
        assertThrows(StockInsuffisantException.class, () -> service.passer(demande(11)));
        verify(commandes, never()).save(any());
        assertEquals(10, souris.getStock());
    }

    @Test
    void annulerRestitueLeStockUneSeuleFois() {
        Commande commande = new Commande(new Client("Test", "test@example.com"));
        commande.ajouterLigne(souris, 4);
        when(commandes.verrouiller(1)).thenReturn(Optional.of(commande));

        service.changerStatut(1, StatutCommande.ANNULEE);
        assertEquals(14, souris.getStock());

        assertThrows(TransitionInterditeException.class,
                () -> service.changerStatut(1, StatutCommande.ANNULEE));
        assertEquals(14, souris.getStock());
    }
}
