package com.eticaret.pattern.recommendation;

import com.eticaret.domain.OrderStatus;
import com.eticaret.domain.Product;
import com.eticaret.repository.OrderItemRepository;
import com.eticaret.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;

/** Verilen ürünle aynı siparişlerde en sık görülen diğer ürünler. */
@Component
public class FrequentlyBoughtTogetherStrategy implements RecommendationStrategy {

    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;

    public FrequentlyBoughtTogetherStrategy(OrderItemRepository orderItemRepository,
                                            ProductRepository productRepository) {
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
    }

    @Override
    public RecommendationType type() {
        return RecommendationType.FREQUENTLY_BOUGHT_TOGETHER;
    }

    @Override
    public List<Product> recommend(RecommendationContext context) {
        if (context.productId() == null) {
            return List.of();
        }
        List<Long> ids = orderItemRepository.findProductIdsBoughtTogether(
                context.productId(), OrderStatus.CANCELLED, PageRequest.of(0, context.limit()));
        return ProductOrdering.inOrder(productRepository.findAllById(ids), ids).stream()
                .filter(p -> p.getStock() > 0)
                .toList();
    }
}
