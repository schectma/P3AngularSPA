package com.p3ngSPA.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.p3ngSPA.backend.models.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
}
