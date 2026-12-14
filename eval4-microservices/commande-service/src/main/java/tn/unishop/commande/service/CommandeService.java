package tn.unishop.commande.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tn.unishop.commande.client.CatalogueClient;
import tn.unishop.commande.client.LigneDemandee;
import tn.unishop.commande.client.LigneReservee;
import tn.unishop.commande.dto.CommandeRequest;
import tn.unishop.commande.dto.CommandeResponse;
import tn.unishop.commande.entity.*;
import tn.unishop.commande.exception.*;
import tn.unishop.commande.repository.ClientRepository;
import tn.unishop.commande.repository.CommandeRepository;
import tn.unishop.commande.repository.ReservationEnCoursRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Une commande touche deux bases : pas de transaction unique, mais une suite de transactions locales
 * avec compensation (saga orchestrée par ce service).
 */
@Service
public class CommandeService {

    private final CommandeRepository commandes;
    private final ClientRepository clients;
    private final ReservationEnCoursRepository enCours;
    private final CatalogueClient catalogue;
    private final Compensation compensation;
    private final TransactionTemplate transaction;

    public CommandeService(CommandeRepository commandes, ClientRepository clients,
                           ReservationEnCoursRepository enCours, CatalogueClient catalogue,
                           Compensation compensation, TransactionTemplate transaction) {
        this.commandes = commandes;
        this.clients = clients;
        this.enCours = enCours;
        this.catalogue = catalogue;
        this.compensation = compensation;
        this.transaction = transaction;
    }

    public CommandeResponse passer(CommandeRequest demande) {
        String reference = UUID.randomUUID().toString();
        // 1. noter l'intention avant tout appel distant
        transaction.executeWithoutResult(s -> enCours.save(new ReservationEnCours(reference, LocalDateTime.now())));
        try {
            // 2. réserver le stock chez le catalogue, hors de toute transaction locale
            List<LigneReservee> reservees = catalogue.reserver(reference, demande.lignes().stream()
                    .map(l -> new LigneDemandee(l.produitId(), l.quantite())).toList());
            // 3. enregistrer la commande et clore l'intention d'un seul bloc
            return transaction.execute(s -> enregistrer(demande, reference, reservees));
        } catch (ResourceNotFoundException | StockInsuffisantException refus) {
            transaction.executeWithoutResult(s -> enCours.supprimer(reference)); // rien n'a été réservé
            throw refus;
        } catch (RuntimeException panne) {
            compensation.annuler(reference);
            throw panne;
        }
    }

    private CommandeResponse enregistrer(CommandeRequest demande, String reference, List<LigneReservee> reservees) {
        if (enCours.supprimer(reference) == 0) {
            throw new TransitionInterditeException("Réservation expirée, veuillez recommencer");
        }
        String nom = demande.nom().trim();
        String email = demande.email().trim();
        Client client = clients.findFirstByEmailIgnoreCaseAndNomIgnoreCase(email, nom)
                .orElseGet(() -> clients.save(new Client(nom, email)));
        Commande commande = new Commande(client, reference);
        reservees.forEach(l -> commande.ajouterLigne(
                new LigneCommande(l.produitId(), l.nom(), l.quantite(), l.prixUnitaire())));
        return CommandeResponse.de(commandes.save(commande));
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> lister() {
        return commandes.findAll().stream().map(CommandeResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public CommandeResponse trouver(Integer id) {
        return commandes.findById(id).map(CommandeResponse::de).orElseThrow(() -> introuvable(id));
    }

    /** Si le catalogue ne répond pas, le statut reste inchangé ; la demande peut être rejouée. */
    @Transactional
    public CommandeResponse changerStatut(Integer id, StatutCommande cible) {
        Commande commande = commandes.verrouiller(id).orElseThrow(() -> introuvable(id));
        if (!commande.getStatut().peutPasserA(cible)) {
            throw new TransitionInterditeException("Transition interdite : " + commande.getStatut() + " -> " + cible);
        }
        if (cible == StatutCommande.ANNULEE) {
            catalogue.liberer(commande.getReferenceReservation());
        }
        commande.setStatut(cible);
        return CommandeResponse.de(commande);
    }

    private ResourceNotFoundException introuvable(Integer id) {
        return new ResourceNotFoundException("Commande introuvable : " + id);
    }
}
