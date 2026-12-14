package tn.unishop.commande.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Écrite avant d'appeler le catalogue, effacée avec l'enregistrement de la commande. */
@Entity
@Table(name = "ReservationEnCours")
public class ReservationEnCours {

    @Id
    @Column(length = 36)
    private String reference;

    @Column(name = "creee_le", nullable = false)
    private LocalDateTime creeeLe;

    protected ReservationEnCours() { }

    public ReservationEnCours(String reference, LocalDateTime creeeLe) {
        this.reference = reference;
        this.creeeLe = creeeLe;
    }

    public String getReference() { return reference; }
}
