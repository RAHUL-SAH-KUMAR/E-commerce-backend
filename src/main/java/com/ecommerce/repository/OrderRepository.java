package com.ecommerce.repository;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Page<Order> findByUserId(Long userId, Pageable pageable);

    long countByStatus(OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status IN ('PAID', 'SHIPPED', 'DELIVERED')")
    BigDecimal sumRevenue();

    @Query("""
            SELECT oi.product.id, oi.productName, SUM(oi.quantity) AS totalQty
            FROM OrderItem oi
            GROUP BY oi.product.id, oi.productName
            ORDER BY totalQty DESC
            """)
    java.util.List<Object[]> findTopProductsBySales();
}
