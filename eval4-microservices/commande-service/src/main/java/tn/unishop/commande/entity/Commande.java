package tn.unishop.commande.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Commande")
public class Commande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @Column(name = "date_commande", nullable = false)
    private LocalDateTime dateCommande;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private StatutCommande statut;

    @Column(name = "montant_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal montantTotal = BigDecimal.ZERO;

    @Column(name = "reference_reservation", nullable = false, length = 36)
    private String referenceReservation;

    @ElementCollection
    @CollectionTable(name = "LigneCommande", joinColumns = @JoinColumn(name = "commande_id"))
    private List<LigneCommande> lignes = new ArrayList<>();

    protected Commande() { }

    public Commande(Client client, String referenceReservation) {
        this.client = client;
        this.referenceReservation = referenceReservation;
        this.dateCommande = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        this.statut = StatutCommande.EN_ATTENTE;
    }

    public void ajouterLigne(LigneCommande ligne) {
        lignes.add(ligne);
        montantTotal = montantTotal.add(ligne.sousTotal());
    }

    public Integer getId() { return id; }
    public Client getClient() { return client; }
    public LocalDateTime getDateCommande() { return dateCommande; }
    public StatutCommande getStatut() { return statut; }
    public void setStatut(StatutCommande statut) { this.statut = statut; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public String getReferenceReservation() { return referenceReservation; }
    public List<LigneCommande> getLignes() { return lignes; }
}
