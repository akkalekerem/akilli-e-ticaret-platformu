package com.eticaret.pattern.recommendation;

/** Öneri için girdi: hangi ürüne bakılıyor (opsiyonel) ve kaç öneri isteniyor. */
public record RecommendationContext(Long productId, int limit) {
}
