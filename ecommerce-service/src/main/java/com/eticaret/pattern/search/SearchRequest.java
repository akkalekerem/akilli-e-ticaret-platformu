package com.eticaret.pattern.search;

import com.eticaret.domain.Product;

import java.math.BigDecimal;
import java.util.List;

/** Arama stratejilerine giden girdi: kullanıcının cümlesi, cümleden çıkarılan bütçe ve katalog. */
public record SearchRequest(String text, BigDecimal budget, List<Product> catalog) {

    public boolean overBudget(Product p) {
        return budget != null && p.getPrice().compareTo(budget) > 0;
    }
}
