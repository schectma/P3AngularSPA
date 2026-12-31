package com.p3ngSPA.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.p3ngSPA.backend.models.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {
    void deleteByCategoryId(Long id);
}
