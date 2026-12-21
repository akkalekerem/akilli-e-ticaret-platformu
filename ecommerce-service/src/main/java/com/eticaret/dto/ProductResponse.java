package com.eticaret.dto;

import com.eticaret.domain.Product;

import java.math.BigDecimal;

public record ProductResponse(Long id, String name, String category, BigDecimal price, int stock) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getCategory(), p.getPrice(), p.getStock());
    }
}
