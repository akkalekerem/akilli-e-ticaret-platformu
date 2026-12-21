package com.eticaret.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Her isteğe bir korelasyon kimliği (X-Correlation-Id) ekler ve süreyi loglar.
 * Bu iş servislerin her birinde ayrı ayrı yapılmak zorunda kalmaz.
 */
@Component
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
    public static final String CORRELATION_HEADER = "X-Correlation-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long start = System.currentTimeMillis();
        String correlationId = UUID.randomUUID().toString();

        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(CORRELATION_HEADER, correlationId)
                .build();
        exchange.getResponse().getHeaders().add(CORRELATION_HEADER, correlationId);

        return chain.filter(exchange.mutate().request(request).build())
                .then(Mono.fromRunnable(() -> log.info("[{}] {} {} -> {} ({} ms)",
                        correlationId,
                        request.getMethod(),
                        request.getURI().getPath(),
                        exchange.getResponse().getStatusCode(),
                        System.currentTimeMillis() - start)));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
