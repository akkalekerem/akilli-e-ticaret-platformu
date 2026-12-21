package com.eticaret.pattern.recommendation;

import com.eticaret.ai.AiAssistant;
import com.eticaret.domain.OrderStatus;
import com.eticaret.domain.Product;
import com.eticaret.repository.OrderItemRepository;
import com.eticaret.repository.ProductRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * STRATEGY deseninin yapay zekâ ile çalışan halkası.
 *
 * Modele şunlar verilir: bakılan ürün, katalog ve "bunu alanlar şunları da aldı" verisi.
 * Model, bu ürünü tamamlayan ürünleri seçer ve her biri için kısa bir gerekçe yazar.
 * - Kurallı stratejiler yalnızca geçmişe bakar; model ise ürünlerin anlamını da kullanır
 *   (ör. hiç birlikte satılmamış olsa da "tablet"e "kalem/kılıf" yakıştırabilir).
 * - Modelin döndürdüğü id'ler katalogla doğrulanır; olmayan ya da stoksuz ürünler atılır.
 * - Sonuçlar ürün başına bellekte saklanır (önbellek): aynı ürün sayfası ikinci kez
 *   açıldığında model tekrar çağrılmaz; hem hızlı hem ücretsiz kotayı korur.
 * - Yapay zekâ kapalıysa boş liste döner; zincirdeki sonraki strateji devreye girer.
 */
@Component
public class LlmRecommendationStrategy implements RecommendationStrategy {

    static final int MAX_PICKS = 6;

    static final Map<String, Object> SCHEMA = Map.of(
            "type", "object",
            "properties", Map.of(
                    "items", Map.of("type", "array",
                            "items", Map.of("type", "object",
                                    "properties", Map.of(
                                            "id", Map.of("type", "integer"),
                                            "reason", Map.of("type", "string",
                                                    "description", "Neden bu ürünle iyi gider, en fazla 12 kelime")),
                                    "required", List.of("id", "reason")))),
            "required", List.of("items"));

    static final String SYSTEM_PROMPT = """
            Sen bir online mağazanın öneri motorusun. Müşteri bir ürünün sayfasına bakıyor.
            Görevin: bu ürünü TAMAMLAYAN (onunla birlikte kullanılan ya da ona eşlik eden) ürünleri seçmek.
            Kurallar:
            - YALNIZCA verilen katalogdaki id'leri kullan; bakılan ürünün kendisini önerme.
            - Stoğu 0 olan ürünleri önerme.
            - "Birlikte satın alınanlar" verisi gerçek siparişlerden gelir; güçlü bir işarettir ama tek ölçüt değildir.
            - En uygundan başlayarak en fazla %d ürün seç.
            - "reason" alanına müşteriye gösterilecek kısa, somut, Türkçe bir gerekçe yaz.
            """.formatted(MAX_PICKS);

    private final AiAssistant ai;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final Map<Long, Map<Long, String>> cache = new ConcurrentHashMap<>();

    public LlmRecommendationStrategy(AiAssistant ai, ProductRepository productRepository,
                                     OrderItemRepository orderItemRepository) {
        this.ai = ai;
        this.productRepository = productRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Override
    public RecommendationType type() {
        return RecommendationType.AI_SUGGESTED;
    }

    @Override
    public List<Product> recommend(RecommendationContext context) {
        if (context.productId() == null) {
            return List.of();
        }
        Map<Long, String> picks = cache.get(context.productId());
        if (picks == null) {
            if (!ai.isAvailable()) {
                return List.of();
            }
            picks = askModel(context.productId());
            if (picks.isEmpty()) {
                return List.of();   // hata ya da boş cevap önbelleğe yazılmaz, sonra yeniden denenir
            }
            cache.put(context.productId(), picks);
        }
        List<Long> ids = List.copyOf(picks.keySet());
        return ProductOrdering.inOrder(productRepository.findAllById(ids), ids).stream()
                .filter(p -> p.getStock() > 0)
                .limit(context.limit())
                .toList();
    }

    @Override
    public Optional<String> reasonFor(RecommendationContext context, Product product) {
        Map<Long, String> picks = cache.get(context.productId());
        return picks == null ? Optional.empty() : Optional.ofNullable(picks.get(product.getId()));
    }

    /** Satış verisi değişince (yeni sipariş) önbellek temizlenebilir. */
    public void clearCache() {
        cache.clear();
    }

    private Map<Long, String> askModel(Long productId) {
        List<Product> catalog = productRepository.findAll();
        Map<Long, Product> byId = catalog.stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        Product viewed = byId.get(productId);
        if (viewed == null) {
            return Map.of();
        }
        List<Long> together = orderItemRepository.findProductIdsBoughtTogether(
                productId, OrderStatus.CANCELLED, PageRequest.of(0, 8));
        return ai.askJson(SYSTEM_PROMPT, userPrompt(viewed, catalog, together, byId), SCHEMA)
                .map(json -> validPicks(json, byId, productId))
                .orElse(Map.of());
    }

    static String userPrompt(Product viewed, List<Product> catalog, List<Long> together, Map<Long, Product> byId) {
        String lines = catalog.stream()
                .map(p -> "%d | %s | %s | %s TL | stok %d".formatted(
                        p.getId(), p.getName(), p.getCategory(), p.getPrice().toPlainString(), p.getStock()))
                .collect(Collectors.joining("\n"));
        String bought = together.isEmpty() ? "(henüz veri yok)" : together.stream()
                .filter(byId::containsKey)
                .map(id -> byId.get(id).getName() + " (id " + id + ")")
                .collect(Collectors.joining(", "));
        return """
                BAKILAN ÜRÜN: %d | %s | %s | %s TL
                %s

                BU ÜRÜNLE AYNI SİPARİŞTE EN SIK ALINANLAR (çoktan aza): %s

                KATALOG (id | ad | kategori | fiyat | stok):
                %s
                """.formatted(viewed.getId(), viewed.getName(), viewed.getCategory(),
                viewed.getPrice().toPlainString(), viewed.getDescription() == null ? "" : viewed.getDescription(),
                bought, lines);
    }

    static Map<Long, String> validPicks(JsonNode json, Map<Long, Product> byId, Long viewedId) {
        Map<Long, String> picks = new LinkedHashMap<>();
        for (JsonNode item : json.path("items")) {
            long id = item.path("id").asLong(-1);
            Product p = byId.get(id);
            String reason = item.path("reason").asText("").strip();
            if (p == null || id == viewedId || p.getStock() <= 0 || picks.containsKey(id)) {
                continue;
            }
            picks.put(id, reason.length() > 120 ? reason.substring(0, 119) + "…" : reason);
            if (picks.size() == MAX_PICKS) {
                break;
            }
        }
        return picks;
    }
}
