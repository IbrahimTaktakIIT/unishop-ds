package tn.unishop.catalogue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.catalogue.dto.ReservationRequest;
import tn.unishop.catalogue.dto.ReservationResponse;
import tn.unishop.catalogue.entity.Produit;
import tn.unishop.catalogue.entity.Reservation;
import tn.unishop.catalogue.entity.StatutReservation;
import tn.unishop.catalogue.exception.ResourceNotFoundException;
import tn.unishop.catalogue.exception.StockInsuffisantException;
import tn.unishop.catalogue.exception.TransitionInterditeException;
import tn.unishop.catalogue.repository.ProduitRepository;
import tn.unishop.catalogue.repository.ReservationRepository;

import java.util.Map;
import java.util.TreeMap;

/** Réserver et libérer sont idempotents : l'appelant peut les rejouer après un délai dépassé. */
@Service
public class ReservationService {

    private final ReservationRepository reservations;
    private final ProduitRepository produits;

    public ReservationService(ReservationRepository reservations, ProduitRepository produits) {
        this.reservations = reservations;
        this.produits = produits;
    }

    /** Toutes les lignes ou aucune. */
    @Transactional
    public ReservationResponse reserver(String reference, ReservationRequest demande) {
        var existante = reservations.findById(reference).orElse(null);
        if (existante != null) {
            if (existante.getStatut() == StatutReservation.LIBEREE) {
                throw new TransitionInterditeException("Réservation déjà annulée : " + reference);
            }
            return ReservationResponse.de(existante);
        }
        Reservation reservation = reservations.saveAndFlush(new Reservation(reference, StatutReservation.RESERVEE));

        Map<Integer, Integer> quantites = new TreeMap<>();
        demande.lignes().forEach(l -> quantites.merge(l.produitId(), l.quantite(), Math::addExact));
        quantites.forEach((produitId, quantite) -> {
            Produit produit = verrouiller(produitId);
            if (produit.getStock() < quantite) {
                throw new StockInsuffisantException("Stock insuffisant pour " + produit.getNom()
                        + " (disponible : " + produit.getStock() + ")");
            }
            produit.retirerDuStock(quantite);
            reservation.ajouter(produit, quantite);
        });
        return ReservationResponse.de(reservation);
    }

    /**
     * Rend le stock. Une référence inconnue est mémorisée comme annulée : une réservation
     * arrivée en retard sera refusée au lieu de bloquer du stock.
     */
    @Transactional
    public void liberer(String reference) {
        if (!reservations.existsById(reference)) {
            reservations.saveAndFlush(new Reservation(reference, StatutReservation.LIBEREE));
            return;
        }
        Reservation reservation = reservations.verrouiller(reference).orElseThrow();
        if (reservation.getStatut() == StatutReservation.RESERVEE) {
            reservation.getLignes().stream()
                    .sorted((a, b) -> a.produitId().compareTo(b.produitId()))
                    .forEach(l -> verrouiller(l.produitId()).remettreEnStock(l.quantite()));
            reservation.liberer();
        }
    }

    private Produit verrouiller(Integer id) {
        return produits.verrouiller(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable : " + id));
    }
}
