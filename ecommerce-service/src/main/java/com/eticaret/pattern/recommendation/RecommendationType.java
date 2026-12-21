package com.eticaret.pattern.recommendation;

public enum RecommendationType {
    /** En çok satılan ürünler. */
    POPULAR,
    /** Aynı kategorideki ürünler. */
    SAME_CATEGORY,
    /** "Bunu alanlar şunları da aldı" - aynı siparişte birlikte alınan ürünler. */
    FREQUENTLY_BOUGHT_TOGETHER
}
