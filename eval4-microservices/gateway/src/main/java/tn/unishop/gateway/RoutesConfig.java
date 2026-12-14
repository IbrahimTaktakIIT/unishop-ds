package tn.unishop.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Seules les interfaces publiques sont routées : /interne/** reste inaccessible par la passerelle. */
@Configuration
public class RoutesConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder,
                               @Value("${catalogue.url}") String catalogue,
                               @Value("${commande.url}") String commande) {
        return builder.routes()
                .route("catalogue", r -> r.path("/api/produits/**").uri(catalogue))
                .route("commandes", r -> r.path("/api/commandes/**").uri(commande))
                .build();
    }
}
