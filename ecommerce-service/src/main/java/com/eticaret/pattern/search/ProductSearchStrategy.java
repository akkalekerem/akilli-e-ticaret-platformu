package com.eticaret.pattern.search;

import java.util.Optional;

/**
 * STRATEGY deseni - Doğal dille aramanın farklı algoritmaları.
 * SmartSearchService stratejileri sırayla dener; ilk cevap veren kazanır.
 * Strateji cevap veremiyorsa (ör. yapay zekâ kapalı) boş döner ve sıradakine geçilir.
 * Sıra, Spring'in @Order anotasyonuyla belirlenir.
 */
public interface ProductSearchStrategy {

    Optional<SearchResult> search(SearchRequest request);
}
