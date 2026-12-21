package com.eticaret.dto;

import com.eticaret.domain.Product;
import com.eticaret.pattern.recommendation.RecommendationType;

import java.math.BigDecimal;
import java.util.List;

/**
 * strategiesUsed: sonuca katkı veren algoritmalar.
 * products: her ürün, onu hangi stratejinin önerdiği bilgisiyle (source) birlikte döner;
 * arayüz bu bilgiyle "Neden önerildi?" etiketini gösterir. reason: yapay zekânın gerekçesi
 * (yalnızca AI_SUGGESTED için dolu).
 */
public record RecommendationResponse(List<RecommendationType> strategiesUsed, List<RecommendedProduct> products) {

    public record RecommendedProduct(Long id, String name, String category, String description,
                                     BigDecimal price, int stock, RecommendationType source, String reason) {

        public static RecommendedProduct of(Product p, RecommendationType source) {
            return of(p, source, null);
        }

        public static RecommendedProduct of(Product p, RecommendationType source, String reason) {
            return new RecommendedProduct(p.getId(), p.getName(), p.getCategory(), p.getDescription(),
                    p.getPrice(), p.getStock(), source, reason);
        }
    }
}
