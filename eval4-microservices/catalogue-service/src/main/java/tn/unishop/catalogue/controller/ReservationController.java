package tn.unishop.catalogue.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.unishop.catalogue.dto.ReservationRequest;
import tn.unishop.catalogue.dto.ReservationResponse;
import tn.unishop.catalogue.service.ReservationService;

/** Interface entre services : la passerelle ne l'expose pas. */
@RestController
@RequestMapping("/interne/reservations")
public class ReservationController {

    private final ReservationService reservations;

    public ReservationController(ReservationService reservations) { this.reservations = reservations; }

    @PutMapping("/{reference}")
    public ReservationResponse reserver(@PathVariable String reference, @Valid @RequestBody ReservationRequest demande) {
        return reservations.reserver(reference, demande);
    }

    @DeleteMapping("/{reference}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void liberer(@PathVariable String reference) {
        reservations.liberer(reference);
    }
}
