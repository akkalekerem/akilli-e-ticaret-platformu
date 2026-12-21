package com.eticaret.pattern.recommendation;

import com.eticaret.domain.Product;

import java.util.Comparator;
import java.util.List;

/** findAllById sırayı korumaz; sorgunun döndürdüğü sıralamayı geri getirir. */
final class ProductOrdering {

    private ProductOrdering() {
    }

    static List<Product> inOrder(List<Product> products, List<Long> orderedIds) {
        return products.stream()
                .sorted(Comparator.comparingInt(p -> orderedIds.indexOf(p.getId())))
                .toList();
    }
}
