package tn.unishop.commande;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.unishop.commande.client.CatalogueClient;
import tn.unishop.commande.client.LigneReservee;
import tn.unishop.commande.dto.CommandeRequest;
import tn.unishop.commande.entity.StatutCommande;
import tn.unishop.commande.exception.CatalogueIndisponibleException;
import tn.unishop.commande.exception.StockInsuffisantException;
import tn.unishop.commande.repository.CommandeRepository;
import tn.unishop.commande.repository.ReservationEnCoursRepository;
import tn.unishop.commande.service.CommandeService;
import tn.unishop.commande.service.RepriseReservations;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** La saga de commande : succès, refus, panne et reprise. Le catalogue est bouchonné. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:commandes;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "commande.reprise.intervalle-ms=3600000", "commande.reprise.age-s=0"})
class CommandeServiceTest {

    @Autowired CommandeService service;
    @Autowired CommandeRepository commandes;
    @Autowired ReservationEnCoursRepository enCours;
    @Autowired RepriseReservations reprise;
    @MockitoBean CatalogueClient catalogue;

    private final CommandeRequest demande = new CommandeRequest("Test", "test@example.com",
            List.of(new CommandeRequest.Ligne(2, 3)));

    @BeforeEach
    void preparer() {
        commandes.deleteAll();
        enCours.deleteAll();
        when(catalogue.reserver(anyString(), any()))
                .thenReturn(List.of(new LigneReservee(2, "Souris", new BigDecimal("49.90"), 3)));
    }

    private void cataloguePanne() {
        when(catalogue.reserver(anyString(), any()))
                .thenThrow(new CatalogueIndisponibleException(new RuntimeException("délai dépassé")));
    }

    @Test
    void commandeEnregistreeAvecCopieDuNomEtDuPrix() {
        var reponse = service.passer(demande);

        assertEquals("Souris", reponse.lignes().get(0).produit());
        assertEquals(new BigDecimal("149.70"), reponse.montantTotal());
        assertEquals(0, enCours.count());
    }

    @Test
    void refusDuCatalogueSansCommandeNiCompensation() {
        when(catalogue.reserver(anyString(), any())).thenThrow(new StockInsuffisantException("Stock insuffisant"));

        assertThrows(StockInsuffisantException.class, () -> service.passer(demande));

        assertEquals(0, commandes.count());
        assertEquals(0, enCours.count());
        verify(catalogue, never()).liberer(anyString());
    }

    @Test
    void panneDuCatalogueCompenseImmediatement() {
        cataloguePanne();

        assertThrows(CatalogueIndisponibleException.class, () -> service.passer(demande));

        verify(catalogue).liberer(anyString());
        assertEquals(0, enCours.count());
        assertEquals(0, commandes.count());
    }

    @Test
    void compensationImpossibleRepriseePlusTard() throws InterruptedException {
        cataloguePanne();
        doThrow(new CatalogueIndisponibleException(new RuntimeException("arrêté")))
                .doNothing().when(catalogue).liberer(anyString());

        assertThrows(CatalogueIndisponibleException.class, () -> service.passer(demande));
        assertEquals(1, enCours.count());

        Thread.sleep(20);
        reprise.reprendre();

        assertEquals(0, enCours.count());
        verify(catalogue, times(2)).liberer(anyString());
    }

    @Test
    void annulationLibereLeStockUneFois() {
        Integer id = service.passer(demande).id();

        service.changerStatut(id, StatutCommande.ANNULEE);

        verify(catalogue).liberer(anyString());
        assertThrows(RuntimeException.class, () -> service.changerStatut(id, StatutCommande.ANNULEE));
        verify(catalogue).liberer(anyString());
    }

    @Test
    void annulationRefuseeSiLeCatalogueEstArrete() {
        Integer id = service.passer(demande).id();
        doThrow(new CatalogueIndisponibleException(new RuntimeException("arrêté"))).when(catalogue).liberer(anyString());

        assertThrows(CatalogueIndisponibleException.class,
                () -> service.changerStatut(id, StatutCommande.ANNULEE));

        assertEquals(StatutCommande.EN_ATTENTE, service.trouver(id).statut());
    }
}
