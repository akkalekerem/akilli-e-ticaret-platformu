package com.eticaret.pattern.search;

import com.eticaret.domain.Product;
import com.eticaret.dto.SmartSearchResponse.Hit;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Kurallı arama (yapay zekâ olmadan). Cümledeki anahtar kelimeler ve eş anlamlıları
 * ürün adı (3 puan), kategori (2) ve açıklamada (1) aranır; bütçeyi aşanlar elenir.
 * Zincirin son halkasıdır: her zaman bir cevap döndürür.
 */
@Component
@Order(2)
public class KeywordSearchStrategy implements ProductSearchStrategy {

    static final int MAX_RESULTS = 6;

    record Scored(Product product, int score, List<String> matched) {
    }

    @Override
    public Optional<SearchResult> search(SearchRequest request) {
        Map<String, List<String>> keywords = QueryAnalyzer.keywords(request.text());
        List<Product> candidates = request.catalog().stream()
                .filter(p -> p.getStock() > 0 && !request.overBudget(p))
                .toList();
        List<Scored> matches = candidates.stream()
                .map(p -> score(p, keywords))
                .filter(s -> s.score() > 0)
                .sorted(Comparator.comparingInt(Scored::score).reversed()
                        .thenComparing(s -> s.product().getPrice(), Comparator.reverseOrder()))
                .limit(MAX_RESULTS)
                .toList();
        if (!matches.isEmpty()) {
            return Optional.of(keywordAnswer(matches, request));
        }
        return Optional.of(request.budget() != null ? budgetOnlyAnswer(candidates, request) : noAnswer());
    }

    static Scored score(Product p, Map<String, List<String>> keywords) {
        List<String> nameWords = QueryAnalyzer.words(p.getName());
        List<String> categoryWords = QueryAnalyzer.words(p.getCategory());
        List<String> descWords = QueryAnalyzer.words(p.getDescription());
        int score = 0;
        List<String> matched = new ArrayList<>();
        for (var keyword : keywords.entrySet()) {
            List<String> stems = keyword.getValue();
            int s = weight(nameWords, stems, 3) + weight(categoryWords, stems, 2) + weight(descWords, stems, 1);
            if (s > 0) {
                score += s;
                matched.add(keyword.getKey());
            }
        }
        return new Scored(p, score, matched);
    }

    private static int weight(List<String> words, List<String> stems, int points) {
        return words.stream().anyMatch(w -> stems.stream().anyMatch(w::startsWith)) ? points : 0;
    }

    private static SearchResult keywordAnswer(List<Scored> matches, SearchRequest request) {
        String budgetText = request.budget() == null ? ""
                : " · bütçen (" + SearchText.money(request.budget()) + ") içinde";
        List<Hit> hits = matches.stream()
                .map(s -> Hit.of(s.product(),
                        "Yazdığın \"" + String.join("\", \"", s.matched()) + "\" ile eşleşiyor" + budgetText))
                .toList();
        String summary = "Yazdıklarındaki anahtar kelimelere göre " + hits.size() + " ürün buldum"
                + (request.budget() == null ? "." : ", hepsi " + SearchText.money(request.budget()) + " ve altında.");
        return new SearchResult("RULES", summary, hits);
    }

    private static SearchResult budgetOnlyAnswer(List<Product> candidates, SearchRequest request) {
        String budget = SearchText.money(request.budget());
        List<Hit> hits = candidates.stream()
                .sorted(Comparator.comparing(Product::getPrice).reversed())
                .limit(MAX_RESULTS)
                .map(p -> Hit.of(p, "Bütçene (" + budget + ") uyuyor"))
                .toList();
        String summary = hits.isEmpty()
                ? budget + " altında stokta ürün yok."
                : "Ürün adı tanıyamadım, ama " + budget + " bütçeye uyan ürünler bunlar.";
        return new SearchResult("RULES", summary, hits);
    }

    private static SearchResult noAnswer() {
        return new SearchResult("RULES",
                "Bununla eşleşen bir ürün bulamadım. Ürün adı, kategori ya da bütçe yazmayı dene.", List.of());
    }
}
