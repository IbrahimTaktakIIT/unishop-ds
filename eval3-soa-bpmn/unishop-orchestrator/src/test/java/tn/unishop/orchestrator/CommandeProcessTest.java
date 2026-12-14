package tn.unishop.orchestrator;

import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.ManagementService;
import org.camunda.bpm.engine.RuntimeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;
import tn.unishop.orchestrator.client.*;
import tn.unishop.orchestrator.service.EtatCommande;
import tn.unishop.orchestrator.service.ProcessusService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Chaque chemin du processus, avec l'API UniShop remplacée par un bouchon. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
        "camunda.bpm.job-execution.enabled=false"})
class CommandeProcessTest {

    @Autowired ProcessusService processus;
    @Autowired ManagementService jobs;
    @Autowired RuntimeService runtime;
    @Autowired HistoryService history;
    @MockitoBean UniShopClient unishop;

    private void catalogue(long id, String prix, int stock) {
        when(unishop.produit(id)).thenReturn(Optional.of(new ProduitApi((int) id, "Produit " + id, new BigDecimal(prix), stock)));
    }

    private void apiAccepte() {
        when(unishop.creer(any(), any(), anyLong(), anyInt())).thenReturn(new CommandeApi(7, "EN_ATTENTE", BigDecimal.TEN));
        when(unishop.confirmer(7)).thenReturn(new CommandeApi(7, "CONFIRMEE", BigDecimal.TEN));
    }

    /** Exécute les points de reprise asynchrones ; une erreur technique consomme un essai. */
    private EtatCommande avancer(String instanceId) {
        for (var job = prochain(instanceId); job != null; job = prochain(instanceId)) {
            try {
                jobs.executeJob(job);
            } catch (RuntimeException attendue) {
                // l'essai est décompté par le moteur
            }
        }
        return processus.etat(instanceId);
    }

    private String prochain(String instanceId) {
        return jobs.createJobQuery().processInstanceId(instanceId).withRetriesLeft().list().stream()
                .findFirst().map(j -> j.getId()).orElse(null);
    }

    private String demarrer(long produit, int quantite) {
        return processus.demarrer("Test", "test@example.com", produit, quantite).instanceId();
    }

    private List<String> activites(String instanceId) {
        return history.createHistoricActivityInstanceQuery().processInstanceId(instanceId).list().stream()
                .map(a -> a.getActivityId()).toList();
    }

    @Test
    void petiteCommandeConfirmeeSansValidation() {
        catalogue(1, "49.90", 10);
        apiAccepte();

        String id = demarrer(1, 2);
        EtatCommande etat = avancer(id);

        assertEquals("CONFIRMEE", etat.etat());
        assertEquals(7, etat.commandeId());
        assertFalse(activites(id).contains("validerCommande"));
    }

    @Test
    void grosseCommandeAttendLaValidationPuisEstConfirmee() {
        catalogue(2, "1899.00", 10);
        apiAccepte();

        String id = demarrer(2, 1);
        assertEquals("EN_ATTENTE_VALIDATION", avancer(id).etat());
        verify(unishop, never()).creer(any(), any(), anyLong(), anyInt());

        var validation = processus.validationsEnAttente().stream().filter(v -> v.instanceId().equals(id)).findFirst().orElseThrow();
        processus.valider(validation.taskId(), true, null);

        assertEquals("CONFIRMEE", avancer(id).etat());
    }

    @Test
    void refusDuValideurSansCreerDeCommande() {
        catalogue(3, "900.00", 10);

        String id = demarrer(3, 1);
        avancer(id);
        var validation = processus.validationsEnAttente().stream().filter(v -> v.instanceId().equals(id)).findFirst().orElseThrow();
        processus.valider(validation.taskId(), false, "Client inconnu");

        EtatCommande etat = avancer(id);
        assertEquals("REJETEE", etat.etat());
        assertEquals("Refusée par le valideur : Client inconnu", etat.motifRejet());
        verify(unishop, never()).creer(any(), any(), anyLong(), anyInt());
    }

    @Test
    void stockInsuffisantRejeteAvantToutAppelDeCreation() {
        catalogue(4, "10.00", 1);

        EtatCommande etat = avancer(demarrer(4, 5));

        assertEquals("REJETEE", etat.etat());
        verify(unishop, never()).creer(any(), any(), anyLong(), anyInt());
    }

    @Test
    void produitInconnuRejete() {
        when(unishop.produit(99)).thenReturn(Optional.empty());

        EtatCommande etat = avancer(demarrer(99, 1));

        assertEquals("REJETEE", etat.etat());
        assertEquals("Produit introuvable : 99", etat.motifRejet());
    }

    @Test
    void refusDeLApiALaCreationSuitLeCheminDErreur() {
        catalogue(5, "10.00", 10);
        when(unishop.creer(any(), any(), anyLong(), anyInt())).thenThrow(new CommandeRefuseeException("Stock insuffisant"));

        String id = demarrer(5, 2);
        EtatCommande etat = avancer(id);

        assertEquals("REJETEE", etat.etat());
        assertEquals("Stock insuffisant", etat.motifRejet());
        assertTrue(activites(id).contains("refusApi"));
        verify(unishop, never()).confirmer(anyLong());
    }

    @Test
    void apiIndisponibleCreeUnIncidentApresTroisEssais() {
        when(unishop.produit(6)).thenThrow(new ResourceAccessException("API arrêtée"));

        String id = demarrer(6, 1);
        EtatCommande etat = avancer(id);

        assertEquals("INCIDENT", etat.etat());
        verify(unishop, times(3)).produit(6);
        assertEquals(1, runtime.createIncidentQuery().processInstanceId(id).count());
    }
}
