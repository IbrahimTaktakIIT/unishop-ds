package tn.unishop.commande.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tn.unishop.commande.exception.CatalogueIndisponibleException;
import tn.unishop.commande.exception.ResourceNotFoundException;
import tn.unishop.commande.exception.StockInsuffisantException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Traduit les réponses HTTP du catalogue en résultats métier ; aucun appel n'attend indéfiniment. */
@Component
public class CatalogueClient {

    private final RestClient http;

    public CatalogueClient(RestClient.Builder builder,
                           @Value("${catalogue.url}") String url,
                           @Value("${catalogue.delai-connexion-ms}") long connexion,
                           @Value("${catalogue.delai-reponse-ms}") long reponse) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(connexion)).build());
        factory.setReadTimeout(Duration.ofMillis(reponse));
        this.http = builder.baseUrl(url).requestFactory(factory).build();
    }

    public List<LigneReservee> reserver(String reference, List<LigneDemandee> lignes) {
        try {
            return http.put().uri("/interne/reservations/{ref}", reference).body(Map.of("lignes", lignes))
                    .retrieve().body(Reservation.class).lignes();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException(message(e));
        } catch (HttpClientErrorException.UnprocessableEntity e) {
            throw new StockInsuffisantException(message(e));
        } catch (RestClientException e) {
            throw new CatalogueIndisponibleException(e);
        }
    }

    public void liberer(String reference) {
        try {
            http.delete().uri("/interne/reservations/{ref}", reference).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new CatalogueIndisponibleException(e);
        }
    }

    private static String message(HttpClientErrorException e) {
        var corps = e.getResponseBodyAs(Erreur.class);
        return corps != null && corps.message() != null ? corps.message() : e.getStatusText();
    }

    private record Reservation(List<LigneReservee> lignes) { }

    private record Erreur(String message) { }
}
