package tn.unishop.catalogue.dto;

import tn.unishop.catalogue.entity.LigneReservee;
import tn.unishop.catalogue.entity.Reservation;
import tn.unishop.catalogue.entity.StatutReservation;

import java.util.List;

public record ReservationResponse(String reference, StatutReservation statut, List<LigneReservee> lignes) {

    public static ReservationResponse de(Reservation r) {
        return new ReservationResponse(r.getId(), r.getStatut(), List.copyOf(r.getLignes()));
    }
}
