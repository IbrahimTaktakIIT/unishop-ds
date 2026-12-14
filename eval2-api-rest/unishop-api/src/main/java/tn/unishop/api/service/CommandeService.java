package tn.unishop.api.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.api.dto.CommandeRequest;
import tn.unishop.api.dto.CommandeResponse;
import tn.unishop.api.entity.*;
import tn.unishop.api.exception.ResourceNotFoundException;
import tn.unishop.api.exception.StockInsuffisantException;
import tn.unishop.api.exception.TransitionInterditeException;
import tn.unishop.api.mapper.CommandeMapper;
import tn.unishop.api.repository.ClientRepository;
import tn.unishop.api.repository.CommandeRepository;
import tn.unishop.api.repository.ProduitRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class CommandeService {

    private final CommandeRepository commandes;
    private final ClientRepository clients;
    private final ProduitRepository produits;
    private final CommandeMapper mapper;

    public CommandeService(CommandeRepository commandes, ClientRepository clients,
                           ProduitRepository produits, CommandeMapper mapper) {
        this.commandes = commandes;
        this.clients = clients;
        this.produits = produits;
        this.mapper = mapper;
    }

    /** Client, commande, lignes et stock dans une seule transaction : tout ou rien. */
    @Transactional
    public CommandeResponse passer(CommandeRequest demande) {
        String nom = demande.nom().trim();
        String email = demande.email().trim();
        Client client = clients.findFirstByEmailIgnoreCaseAndNomIgnoreCase(email, nom)
                .orElseGet(() -> clients.save(new Client(nom, email)));

        Commande commande = new Commande(client);
        quantitesParProduit(demande).forEach((produitId, quantite) -> {
            Produit produit = produits.verrouiller(produitId)
                    .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable : " + produitId));
            if (produit.getStock() < quantite) {
                throw new StockInsuffisantException("Stock insuffisant pour " + produit.getNom()
                        + " (disponible : " + produit.getStock() + ")");
            }
            produit.retirerDuStock(quantite);
            commande.ajouterLigne(produit, quantite);
        });
        return mapper.toResponse(commandes.save(commande));
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> lister() {
        return commandes.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CommandeResponse trouver(Integer id) {
        return mapper.toResponse(charger(id));
    }

    @Transactional
    public CommandeResponse changerStatut(Integer id, StatutCommande cible) {
        // Verrou sur la commande : deux changements de statut simultanés passent l'un après l'autre
        Commande commande = commandes.verrouiller(id).orElseThrow(() -> introuvable(id));
        if (!commande.getStatut().peutPasserA(cible)) {
            throw new TransitionInterditeException("Transition interdite : " + commande.getStatut() + " -> " + cible);
        }
        if (cible == StatutCommande.ANNULEE) {
            restituerStock(commande);
        }
        commande.setStatut(cible);
        return mapper.toResponse(commande);
    }

    /** Verrouille les produits dans le même ordre que {@link #passer} avant de les recréditer. */
    private void restituerStock(Commande commande) {
        commande.getLignes().stream()
                .sorted(Comparator.comparing(l -> l.getProduit().getId()))
                .forEach(l -> produits.verrouiller(l.getProduit().getId())
                        .orElseThrow()
                        .remettreEnStock(l.getQuantite()));
    }

    /**
     * Regroupe les lignes d'un même produit (la clé de LigneCommande est (commande, produit)).
     * L'ordre par identifiant fait verrouiller les produits toujours dans le même ordre.
     */
    private Map<Integer, Integer> quantitesParProduit(CommandeRequest demande) {
        Map<Integer, Integer> quantites = new TreeMap<>();
        demande.lignes().forEach(l -> quantites.merge(l.produitId(), l.quantite(), Math::addExact));
        return quantites;
    }

    private Commande charger(Integer id) {
        return commandes.findById(id).orElseThrow(() -> introuvable(id));
    }

    private ResourceNotFoundException introuvable(Integer id) {
        return new ResourceNotFoundException("Commande introuvable : " + id);
    }
}
