package com.eticaret.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway (mimari desen).
 * İstemciler yalnızca bu uygulamayla (port 8080) konuşur; istekler arkadaki
 * servislere yönlendirilir. Kimlik doğrulama ve loglama burada, tek noktada yapılır.
 */
@SpringBootApplication
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
