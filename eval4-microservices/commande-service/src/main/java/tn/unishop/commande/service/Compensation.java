package tn.unishop.commande.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tn.unishop.commande.client.CatalogueClient;
import tn.unishop.commande.repository.ReservationEnCoursRepository;

/** Défait une réservation dont la commande n'a pas été enregistrée. */
@Component
public class Compensation {

    private static final Logger LOG = LoggerFactory.getLogger(Compensation.class);

    private final ReservationEnCoursRepository enCours;
    private final CatalogueClient catalogue;
    private final TransactionTemplate transaction;

    public Compensation(ReservationEnCoursRepository enCours, CatalogueClient catalogue,
                        TransactionTemplate transaction) {
        this.enCours = enCours;
        this.catalogue = catalogue;
        this.transaction = transaction;
    }

    /** En cas d'échec l'entrée reste au journal : {@link RepriseReservations} réessaiera. */
    public void annuler(String reference) {
        try {
            transaction.executeWithoutResult(statut -> enCours.verrouiller(reference).ifPresent(entree -> {
                catalogue.liberer(reference);
                enCours.delete(entree);
                LOG.info("Réservation {} annulée", reference);
            }));
        } catch (RuntimeException e) {
            LOG.warn("Réservation {} à annuler plus tard : {}", reference, e.getMessage());
        }
    }
}
