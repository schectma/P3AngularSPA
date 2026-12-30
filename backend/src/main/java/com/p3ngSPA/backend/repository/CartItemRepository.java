package com.p3ngSPA.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.p3ngSPA.backend.models.CartItem;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    public List<CartItem> findAllByCart_Id(Long id);
}
