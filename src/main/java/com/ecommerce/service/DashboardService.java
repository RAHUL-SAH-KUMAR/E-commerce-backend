package com.ecommerce.service;

import com.ecommerce.dto.DashboardResponse;
import com.ecommerce.entity.OrderStatus;
import com.ecommerce.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        List<DashboardResponse.TopProduct> topProducts = orderRepository.findTopProductsBySales().stream()
                .limit(5)
                .map(row -> DashboardResponse.TopProduct.builder()
                        .productId((Long) row[0])
                        .productName((String) row[1])
                        .unitsSold(((Number) row[2]).longValue())
                        .build())
                .toList();

        return DashboardResponse.builder()
                .totalOrders(orderRepository.count())
                .pendingOrders(orderRepository.countByStatus(OrderStatus.PENDING))
                .deliveredOrders(orderRepository.countByStatus(OrderStatus.DELIVERED))
                .totalRevenue(orderRepository.sumRevenue())
                .topProducts(topProducts)
                .build();
    }
}
