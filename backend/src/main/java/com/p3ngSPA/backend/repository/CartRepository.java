package com.p3ngSPA.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.p3ngSPA.backend.models.Cart;

public interface CartRepository extends JpaRepository<Cart, Long> {
}
