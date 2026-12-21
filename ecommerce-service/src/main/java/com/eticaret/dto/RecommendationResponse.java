package com.eticaret.dto;

import com.eticaret.pattern.recommendation.RecommendationType;

import java.util.List;

/** strategiesUsed: sonuca katkı veren algoritmalar (hangi stratejinin çalıştığını göstermek için). */
public record RecommendationResponse(List<RecommendationType> strategiesUsed, List<ProductResponse> products) {
}
