package com.eticaret.pattern;

import com.eticaret.ai.AiAssistant;
import com.eticaret.ai.FakeLlmClient;
import com.eticaret.domain.Product;
import com.eticaret.pattern.recommendation.LlmRecommendationStrategy;
import com.eticaret.pattern.recommendation.RecommendationContext;
import com.eticaret.repository.OrderItemRepository;
import com.eticaret.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyLong;

class LlmRecommendationStrategyTest {

    static Product product(long id, String name, int stock) {
        Product p = new Product(name, "Elektronik", new BigDecimal("100"), stock);
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    final List<Product> catalog = List.of(product(1, "Tablet", 5), product(2, "Kalem", 5),
            product(3, "Kılıf", 5), product(4, "Klavye", 0));

    LlmRecommendationStrategy strategy(FakeLlmClient llm) {
        ProductRepository products = Mockito.mock(ProductRepository.class);
        OrderItemRepository items = Mockito.mock(OrderItemRepository.class);
        Mockito.when(products.findAll()).thenReturn(catalog);
        Mockito.when(products.findAllById(anyIterable())).thenAnswer(inv -> {
            Collection<Long> ids = (Collection<Long>) inv.getArgument(0);
            return catalog.stream().filter(p -> ids.contains(p.getId())).toList();
        });
        Mockito.when(items.findProductIdsBoughtTogether(anyLong(), any(), any())).thenReturn(List.of(3L));
        return new LlmRecommendationStrategy(new AiAssistant(llm, new ObjectMapper()), products, items);
    }

    @Test
    void keepsModelOrderDropsInvalidIdsAndCachesTheAnswer() {
        FakeLlmClient llm = FakeLlmClient.answering("""
                {"items":[{"id":2,"reason":"Not almak için"},{"id":1,"reason":"kendisi"},
                          {"id":4,"reason":"stokta yok"},{"id":42,"reason":"uydurma"},
                          {"id":3,"reason":"Ekranı korur"}]}""");
        LlmRecommendationStrategy s = strategy(llm);
        RecommendationContext ctx = new RecommendationContext(1L, 4);

        assertThat(s.recommend(ctx)).extracting(Product::getName).containsExactly("Kalem", "Kılıf");
        assertThat(s.reasonFor(ctx, catalog.get(1))).contains("Not almak için");
        assertThat(llm.userPrompts.get(0)).contains("Kılıf (id 3)");   // birlikte alınanlar modele verilir

        s.recommend(ctx);
        assertThat(llm.userPrompts).hasSize(1);                        // ikinci çağrı önbellekten
    }

    @Test
    void returnsEmptyWhenModelFailsSoTheChainContinues() {
        assertThat(strategy(FakeLlmClient.failing()).recommend(new RecommendationContext(1L, 4))).isEmpty();
    }
}
