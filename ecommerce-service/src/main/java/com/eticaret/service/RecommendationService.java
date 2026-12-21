package com.eticaret.service;

import com.eticaret.domain.Product;
import com.eticaret.dto.RecommendationResponse;
import com.eticaret.dto.RecommendationResponse.RecommendedProduct;
import com.eticaret.pattern.recommendation.RecommendationContext;
import com.eticaret.pattern.recommendation.RecommendationStrategy;
import com.eticaret.pattern.recommendation.RecommendationStrategyFactory;
import com.eticaret.pattern.recommendation.RecommendationType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * "Akıllı" öneri servisi.
 * - Tür açıkça istenirse yalnızca o strateji çalışır.
 * - İstenmezse en kişisel olandan en genele doğru stratejiler sırayla denenir ve
 *   liste dolana kadar sonuçlar birleştirilir:
 *   FREQUENTLY_BOUGHT_TOGETHER -> SAME_CATEGORY -> POPULAR
 *   Böylece yeni bir ürün (henüz satış verisi yok) için bile öneri boş dönmez.
 * - useAi=true ise zincirin başına yapay zekâ stratejisi (AI_SUGGESTED) eklenir. Yapay zekâ
 *   kapalıysa ya da hata verirse o halka boş döner ve zincir kurallı stratejilerle devam eder.
 */
@Service
@Transactional(readOnly = true)
public class RecommendationService {

    private static final List<RecommendationType> FALLBACK_CHAIN = List.of(
            RecommendationType.FREQUENTLY_BOUGHT_TOGETHER,
            RecommendationType.SAME_CATEGORY,
            RecommendationType.POPULAR);

    private final RecommendationStrategyFactory factory;

    public RecommendationService(RecommendationStrategyFactory factory) {
        this.factory = factory;
    }

    public RecommendationResponse recommend(Long productId, RecommendationType type, int limit) {
        return recommend(productId, type, limit, false);
    }

    public RecommendationResponse recommend(Long productId, RecommendationType type, int limit, boolean useAi) {
        if (limit < 1 || limit > 20) {
            throw new IllegalArgumentException("limit 1 ile 20 arasında olmalı");
        }
        RecommendationContext context = new RecommendationContext(productId, limit);
        List<RecommendationType> chain = new ArrayList<>();
        if (type != null) {
            chain.add(type);
        } else {
            if (useAi && productId != null) {
                chain.add(RecommendationType.AI_SUGGESTED);
            }
            chain.addAll(FALLBACK_CHAIN);
        }

        Map<Long, RecommendedProduct> collected = new LinkedHashMap<>();
        List<RecommendationType> used = new ArrayList<>();
        for (RecommendationType t : chain) {
            if (collected.size() >= limit) {
                break;
            }
            int before = collected.size();
            RecommendationStrategy strategy = factory.create(t);
            for (Product p : strategy.recommend(context)) {
                if (collected.size() >= limit) {
                    break;
                }
                if (!p.getId().equals(productId)) {
                    collected.putIfAbsent(p.getId(),
                            RecommendedProduct.of(p, t, strategy.reasonFor(context, p).orElse(null)));
                }
            }
            if (collected.size() > before) {
                used.add(t);
            }
        }
        return new RecommendationResponse(used, List.copyOf(collected.values()));
    }
}
