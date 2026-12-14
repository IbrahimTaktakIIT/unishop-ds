package tn.unishop.commande.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.unishop.commande.repository.ReservationEnCoursRepository;

import java.time.LocalDateTime;

/** Rattrape les compensations manquées : catalogue en panne ou service arrêté en pleine commande. */
@Component
public class RepriseReservations {

    private final ReservationEnCoursRepository enCours;
    private final Compensation compensation;
    private final long ageSecondes;

    public RepriseReservations(ReservationEnCoursRepository enCours, Compensation compensation,
                               @Value("${commande.reprise.age-s}") long ageSecondes) {
        this.enCours = enCours;
        this.compensation = compensation;
        this.ageSecondes = ageSecondes;
    }

    @Scheduled(fixedDelayString = "${commande.reprise.intervalle-ms}")
    public void reprendre() {
        enCours.findByCreeeLeBefore(LocalDateTime.now().minusSeconds(ageSecondes))
                .forEach(entree -> compensation.annuler(entree.getReference()));
    }
}
