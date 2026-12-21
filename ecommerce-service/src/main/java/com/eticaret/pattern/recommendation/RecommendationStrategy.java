package com.eticaret.pattern.recommendation;

import com.eticaret.domain.Product;

import java.util.List;

/**
 * STRATEGY deseni - Farklı öneri algoritmaları aynı arayüzü uygular.
 * İleride LLM tabanlı ya da makine öğrenmesi tabanlı bir algoritma
 * eklenmek istendiğinde yalnızca yeni bir sınıf yazılır.
 */
public interface RecommendationStrategy {

    RecommendationType type();

    List<Product> recommend(RecommendationContext context);
}
