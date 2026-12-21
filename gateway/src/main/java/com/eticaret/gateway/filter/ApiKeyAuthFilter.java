package com.eticaret.gateway.filter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Basit kimlik doğrulama: veri değiştiren (POST/PUT/PATCH/DELETE) isteklerde
 * X-API-KEY başlığı zorunludur. Ürün listeleme gibi GET istekleri herkese açıktır.
 * Gerçek bir sistemde burası JWT doğrulaması olurdu; önemli olan bu kontrolün
 * gateway'de, tek bir yerde yapılmasıdır.
 */
@Component
public class ApiKeyAuthFilter implements GlobalFilter, Ordered {

    public static final String API_KEY_HEADER = "X-API-KEY";

    private final String apiKey;

    public ApiKeyAuthFilter(@Value("${gateway.api-key}") String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        HttpMethod method = exchange.getRequest().getMethod();
        boolean readOnly = HttpMethod.GET.equals(method) || HttpMethod.OPTIONS.equals(method);

        if (readOnly) {
            return chain.filter(exchange);
        }
        String provided = exchange.getRequest().getHeaders().getFirst(API_KEY_HEADER);
        if (!apiKey.equals(provided)) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
