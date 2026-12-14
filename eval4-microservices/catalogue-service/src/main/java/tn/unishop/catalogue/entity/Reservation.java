package tn.unishop.catalogue.entity;

import jakarta.persistence.*;
import org.springframework.data.domain.Persistable;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Stock mis de côté pour une commande, identifié par une référence choisie par l'appelant. */
@Entity
@Table(name = "Reservation")
public class Reservation implements Persistable<String> {

    @Id
    @Column(length = 36)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private StatutReservation statut;

    @Column(name = "creee_le", nullable = false)
    private LocalDateTime creeeLe;

    @ElementCollection
    @CollectionTable(name = "LigneReservation", joinColumns = @JoinColumn(name = "reservation_ref"))
    private List<LigneReservee> lignes = new ArrayList<>();

    @Transient
    private boolean nouvelle;

    protected Reservation() { }

    public Reservation(String reference, StatutReservation statut) {
        this.reference = reference;
        this.statut = statut;
        this.creeeLe = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        this.nouvelle = true;
    }

    public void ajouter(Produit produit, int quantite) {
        lignes.add(new LigneReservee(produit.getId(), produit.getNom(), produit.getPrix(), quantite));
    }

    public void liberer() { statut = StatutReservation.LIBEREE; }

    @Override public String getId() { return reference; }
    /** Force un INSERT : la clé primaire arbitre deux demandes concurrentes sur la même référence. */
    @Override public boolean isNew() { return nouvelle; }
    public StatutReservation getStatut() { return statut; }
    public List<LigneReservee> getLignes() { return lignes; }
}
