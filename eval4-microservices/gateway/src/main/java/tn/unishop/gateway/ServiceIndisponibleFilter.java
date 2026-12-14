package tn.unishop.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;

/** Un service arrêté donne 503 (réessayable) et non une erreur interne. */
@Component
public class ServiceIndisponibleFilter implements GlobalFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange).onErrorResume(ConnectException.class, e -> {
            var reponse = exchange.getResponse();
            reponse.setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
            reponse.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            byte[] corps = "{\"status\":503,\"message\":\"Service momentanément indisponible\"}"
                    .getBytes(StandardCharsets.UTF_8);
            return reponse.writeWith(Mono.just(reponse.bufferFactory().wrap(corps)));
        });
    }
}
