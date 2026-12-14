package tn.unishop.catalogue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tn.unishop.catalogue.dto.ReservationRequest;
import tn.unishop.catalogue.entity.Produit;
import tn.unishop.catalogue.exception.StockInsuffisantException;
import tn.unishop.catalogue.exception.TransitionInterditeException;
import tn.unishop.catalogue.repository.ProduitRepository;
import tn.unishop.catalogue.repository.ReservationRepository;
import tn.unishop.catalogue.service.ReservationService;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Règles de réservation sur une base réelle en mémoire (transactions comprises). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:catalogue;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"})
class ReservationServiceTest {

    @Autowired ReservationService service;
    @Autowired ProduitRepository produits;
    @Autowired ReservationRepository reservations;

    private Integer souris;
    private Integer clavier;

    @BeforeEach
    void preparer() {
        reservations.deleteAll();
        produits.deleteAll();
        souris = produits.save(new Produit(null, "Souris", "", new BigDecimal("49.90"), "Accessoires", 10)).getId();
        clavier = produits.save(new Produit(null, "Clavier", "", new BigDecimal("69.00"), "Accessoires", 2)).getId();
    }

    private ReservationRequest demande(Integer... paires) {
        List<ReservationRequest.Ligne> lignes = new java.util.ArrayList<>();
        for (int i = 0; i < paires.length; i += 2) lignes.add(new ReservationRequest.Ligne(paires[i], paires[i + 1]));
        return new ReservationRequest(lignes);
    }

    private int stock(Integer id) {
        return produits.findById(id).orElseThrow().getStock();
    }

    @Test
    void reserverDeuxFoisLaMemeReferenceNeDecrementeQuUneFois() {
        service.reserver("ref-1", demande(souris, 3));
        var rejouee = service.reserver("ref-1", demande(souris, 3));

        assertEquals(7, stock(souris));
        assertEquals(1, rejouee.lignes().size());
    }

    @Test
    void uneLigneImpossibleAnnuleToutesLesAutres() {
        assertThrows(StockInsuffisantException.class,
                () -> service.reserver("ref-2", demande(souris, 3, clavier, 5)));

        assertEquals(10, stock(souris));
        assertFalse(reservations.existsById("ref-2"));
    }

    @Test
    void libererRendLeStockUneSeuleFois() {
        service.reserver("ref-3", demande(souris, 4));

        service.liberer("ref-3");
        service.liberer("ref-3");

        assertEquals(10, stock(souris));
    }

    @Test
    void uneReservationArriveeApresSonAnnulationEstRefusee() {
        service.liberer("ref-4");

        assertThrows(TransitionInterditeException.class, () -> service.reserver("ref-4", demande(souris, 1)));
        assertEquals(10, stock(souris));
    }
}
