package com.eticaret.service;

import com.eticaret.ai.AiAssistant;
import com.eticaret.dto.SmartSearchResponse;
import com.eticaret.pattern.search.ProductSearchStrategy;
import com.eticaret.pattern.search.QueryAnalyzer;
import com.eticaret.pattern.search.SearchRequest;
import com.eticaret.pattern.search.SearchResult;
import com.eticaret.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Doğal dille ürün arama ("Ne arıyorsun? Anlat, bulalım").
 *
 * Arama algoritmaları STRATEGY deseniyle ayrı sınıflardadır (pattern/search):
 *  1) AiSearchStrategy      - yapay zekâ açıksa modelin seçimi (doğrulanarak),
 *  2) KeywordSearchStrategy - yapay zekâ yoksa ya da hata verirse kurallı arama.
 * Bu servis yalnızca bağlamı hazırlar (katalog + bütçe) ve stratejileri sırayla dener.
 */
@Service
public class SmartSearchService {

    private final ProductRepository productRepository;
    private final List<ProductSearchStrategy> strategies;
    private final AiAssistant ai;

    public SmartSearchService(ProductRepository productRepository, List<ProductSearchStrategy> strategies,
                              AiAssistant ai) {
        this.productRepository = productRepository;
        this.strategies = strategies;
        this.ai = ai;
    }

    public SmartSearchResponse search(String query) {
        String text = query.strip();
        BigDecimal budget = QueryAnalyzer.parseBudget(text).orElse(null);
        SearchRequest request = new SearchRequest(text, budget, productRepository.findAll());
        SearchResult result = strategies.stream()
                .flatMap(s -> s.search(request).stream())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Hiçbir arama stratejisi cevap vermedi"));
        var status = ai.status();
        return new SmartSearchResponse(result.mode(), status.provider(), status.model(),
                result.summary(), budget, result.items());
    }
}
