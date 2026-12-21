package com.eticaret.pattern.recommendation;

import com.eticaret.domain.Product;
import com.eticaret.repository.ProductRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SameCategoryStrategy implements RecommendationStrategy {

    private final ProductRepository productRepository;

    public SameCategoryStrategy(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public RecommendationType type() {
        return RecommendationType.SAME_CATEGORY;
    }

    @Override
    public List<Product> recommend(RecommendationContext context) {
        if (context.productId() == null) {
            return List.of();
        }
        return productRepository.findById(context.productId())
                .map(p -> productRepository
                        .findByCategoryAndIdNotAndStockGreaterThanOrderByPriceAsc(p.getCategory(), p.getId(), 0)
                        .stream().limit(context.limit()).toList())
                .orElse(List.of());
    }
}
