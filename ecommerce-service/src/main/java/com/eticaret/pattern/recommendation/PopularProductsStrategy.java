package com.eticaret.pattern.recommendation;

import com.eticaret.domain.OrderStatus;
import com.eticaret.domain.Product;
import com.eticaret.repository.OrderItemRepository;
import com.eticaret.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PopularProductsStrategy implements RecommendationStrategy {

    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;

    public PopularProductsStrategy(OrderItemRepository orderItemRepository, ProductRepository productRepository) {
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
    }

    @Override
    public RecommendationType type() {
        return RecommendationType.POPULAR;
    }

    @Override
    public List<Product> recommend(RecommendationContext context) {
        List<Long> ids = orderItemRepository.findBestSellingProductIds(
                OrderStatus.CANCELLED, PageRequest.of(0, context.limit() + 1));
        return ProductOrdering.inOrder(productRepository.findAllById(ids), ids).stream()
                .filter(p -> !p.getId().equals(context.productId()))
                .filter(p -> p.getStock() > 0)
                .limit(context.limit())
                .toList();
    }
}
