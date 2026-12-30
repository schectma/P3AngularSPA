package com.p3ngSPA.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.p3ngSPA.backend.models.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
}
