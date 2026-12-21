package com.eticaret.pattern.recommendation;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** FACTORY deseni - İstenen öneri türüne karşılık gelen stratejiyi verir. */
@Component
public class RecommendationStrategyFactory {

    private final Map<RecommendationType, RecommendationStrategy> strategies =
            new EnumMap<>(RecommendationType.class);

    public RecommendationStrategyFactory(List<RecommendationStrategy> all) {
        all.forEach(s -> strategies.put(s.type(), s));
    }

    public RecommendationStrategy create(RecommendationType type) {
        RecommendationStrategy strategy = strategies.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("Desteklenmeyen öneri türü: " + type);
        }
        return strategy;
    }
}
