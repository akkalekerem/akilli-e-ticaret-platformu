package com.eticaret.repository;

import com.eticaret.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByNameContainingIgnoreCase(String name);

    List<Product> findByCategoryIgnoreCase(String category);

    List<Product> findByCategoryAndIdNotAndStockGreaterThanOrderByPriceAsc(String category, Long id, int stock);
}
