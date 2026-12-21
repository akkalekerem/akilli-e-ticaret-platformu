package com.eticaret.dto;

import com.eticaret.domain.Product;

import java.math.BigDecimal;

public record ProductResponse(Long id, String name, String category, String description, BigDecimal price, int stock) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getCategory(), p.getDescription(), p.getPrice(), p.getStock());
    }
}
