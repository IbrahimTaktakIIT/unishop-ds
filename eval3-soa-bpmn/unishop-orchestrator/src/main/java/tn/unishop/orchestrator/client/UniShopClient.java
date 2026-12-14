package tn.unishop.orchestrator.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Seul point de contact avec UniShop : des appels HTTP à son API REST. */
@Component
public class UniShopClient {

    private final RestClient http;

    public UniShopClient(RestClient.Builder builder, @Value("${unishop.api.url}") String url) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.http = builder.baseUrl(url).requestFactory(factory).build();
    }

    public Optional<ProduitApi> produit(long id) {
        try {
            return Optional.of(http.get().uri("/api/produits/{id}", id).retrieve().body(ProduitApi.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    public CommandeApi creer(String nom, String email, long produitId, int quantite) {
        var demande = Map.of("nom", nom, "email", email,
                "lignes", List.of(Map.of("produitId", produitId, "quantite", quantite)));
        try {
            return http.post().uri("/api/commandes").body(demande).retrieve().body(CommandeApi.class);
        } catch (HttpClientErrorException e) {
            throw new CommandeRefuseeException(message(e));
        }
    }

    /** Peut être rejoué sans risque : une commande déjà confirmée est un succès. */
    public CommandeApi confirmer(long id) {
        try {
            return http.patch().uri("/api/commandes/{id}/statut", id)
                    .body(Map.of("statut", "CONFIRMEE")).retrieve().body(CommandeApi.class);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                CommandeApi actuelle = http.get().uri("/api/commandes/{id}", id).retrieve().body(CommandeApi.class);
                if ("CONFIRMEE".equals(actuelle.statut())) return actuelle;
            }
            throw e;
        }
    }

    private static String message(HttpClientErrorException e) {
        var corps = e.getResponseBodyAs(Erreur.class);
        return corps != null && corps.message() != null ? corps.message() : e.getStatusText();
    }

    private record Erreur(String message) { }
}
