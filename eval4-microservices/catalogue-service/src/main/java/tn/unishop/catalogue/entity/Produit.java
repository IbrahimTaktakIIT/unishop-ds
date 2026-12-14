package tn.unishop.catalogue.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "Produit")
public class Produit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 120)
    private String nom;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    @Column(nullable = false, length = 80)
    private String categorie;

    @Column(nullable = false)
    private int stock;

    protected Produit() { }

    public Produit(Integer id, String nom, String description, BigDecimal prix, String categorie, int stock) {
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.prix = prix;
        this.categorie = categorie;
        this.stock = stock;
    }

    /** La règle de stock vit avec la donnée : le stock ne peut pas devenir négatif. */
    public void retirerDuStock(int quantite) {
        if (quantite > stock) {
            throw new IllegalStateException("Stock insuffisant");
        }
        stock -= quantite;
    }

    public void remettreEnStock(int quantite) {
        stock += quantite;
    }

    public Integer getId() { return id; }
    public String getNom() { return nom; }
    public String getDescription() { return description; }
    public BigDecimal getPrix() { return prix; }
    public String getCategorie() { return categorie; }
    public int getStock() { return stock; }
}
