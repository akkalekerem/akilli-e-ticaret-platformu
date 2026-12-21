package com.eticaret.repository;

import com.eticaret.domain.OrderItem;
import com.eticaret.domain.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /** İptal edilmemiş siparişlerde toplam satış adedine göre en çok satan ürünler. */
    @Query("""
            select oi.product.id from OrderItem oi
            where oi.order.status <> :excluded
            group by oi.product.id
            order by sum(oi.quantity) desc
            """)
    List<Long> findBestSellingProductIds(@Param("excluded") OrderStatus excluded, Pageable pageable);

    /** Verilen ürünü içeren siparişlerde birlikte en sık alınan diğer ürünler. */
    @Query("""
            select other.product.id from OrderItem base, OrderItem other
            where other.order = base.order
              and base.product.id = :productId
              and other.product.id <> :productId
              and base.order.status <> :excluded
            group by other.product.id
            order by count(other) desc
            """)
    List<Long> findProductIdsBoughtTogether(@Param("productId") Long productId,
                                            @Param("excluded") OrderStatus excluded,
                                            Pageable pageable);
}
