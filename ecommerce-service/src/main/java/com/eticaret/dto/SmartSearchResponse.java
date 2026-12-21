package com.eticaret.dto;

import com.eticaret.domain.Product;

import java.math.BigDecimal;
import java.util.List;

/**
 * mode: AI (yapay zekâ yanıtladı) ya da RULES (anahtar yok / hata oldu, kurallı arama).
 * summary: kullanıcıya gösterilecek kısa açıklama.
 * items: önerilen ürünler; her biri "neden bu ürün?" sorusunun cevabıyla (reason) gelir.
 */
public record SmartSearchResponse(String mode, String provider, String model, String summary,
                                  BigDecimal budget, List<Hit> items) {

    public record Hit(Long id, String name, String category, String description,
                      BigDecimal price, int stock, String reason) {

        public static Hit of(Product p, String reason) {
            return new Hit(p.getId(), p.getName(), p.getCategory(), p.getDescription(),
                    p.getPrice(), p.getStock(), reason);
        }
    }
}
