package com.eticaret;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class EcommerceApplication {
    public static void main(String[] args) {
        // Bilgisayarda (Windows ayarlarında) bir proxy tanımlıysa Java da onu kullansın;
        // tarayıcı internete çıkabilirken Java'nın çıkamaması sorununu önler.
        System.setProperty("java.net.useSystemProxies", "true");
        SpringApplication.run(EcommerceApplication.class, args);
    }
}
