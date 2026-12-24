package com.p3ngSPA.backend.repository;

import java.math.BigDecimal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.p3ngSPA.backend.models.Listing;

public interface ListingRepository extends JpaRepository<Listing, Long> {

    Page<Listing> findByProductIdAndActiveTrue(Long productId, Pageable pageable);
    Page<Listing> findBySellerIdAndActiveTrue(Long sellerId, Pageable pageable);
    Page<Listing> findByPriceBetweenAndActiveTrue(BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);
    Page<Listing> findByProductCategoryIdAndActiveTrue(Long categoryId, Pageable pageable);
    @Query(
        value = """
            SELECT l
            FROM Listing l
            JOIN FETCH l.product p
            WHERE l.active = true
              AND LOWER(l.name) LIKE LOWER(CONCAT('%', :query, '%'))
            """,
        countQuery = """
            SELECT COUNT(l)
            FROM Listing l
            WHERE l.active = true
              AND LOWER(l.name) LIKE LOWER(CONCAT('%', :query, '%'))
            """
    )
    Page<Listing> searchActiveByName(@Param("query") String query, Pageable pageable);
}