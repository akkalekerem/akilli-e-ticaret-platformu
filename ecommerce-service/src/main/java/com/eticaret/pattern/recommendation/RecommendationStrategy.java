package com.eticaret.pattern.recommendation;

import com.eticaret.domain.Product;

import java.util.List;
import java.util.Optional;

/**
 * STRATEGY deseni - Farklı öneri algoritmaları aynı arayüzü uygular.
 * İleride LLM tabanlı ya da makine öğrenmesi tabanlı bir algoritma
 * eklenmek istendiğinde yalnızca yeni bir sınıf yazılır.
 */
public interface RecommendationStrategy {

    RecommendationType type();

    List<Product> recommend(RecommendationContext context);

    /**
     * Bu ürün neden önerildi? Kurallı stratejilerin gerekçesi türlerinden bellidir
     * (arayüz yazar); yapay zekâ stratejisi her ürün için kendi cümlesini döndürür.
     */
    default Optional<String> reasonFor(RecommendationContext context, Product product) {
        return Optional.empty();
    }
}
