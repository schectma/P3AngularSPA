package com.p3ngSPA.backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.SaleTypeEnum;


public interface ListingRepository extends JpaRepository<Listing, Long>, JpaSpecificationExecutor<Listing> {

    // Page<Listing> findByProductIdAndActiveTrue(Long productId, Pageable pageable);
    // Page<Listing> findBySellerIdAndActiveTrue(Long sellerId, Pageable pageable);
    // Page<Listing> findByPriceBetweenAndActiveTrue(double minPrice, double maxPrice, Pageable pageable);
    // Page<Listing> findBySaleType(SaleTypeEnum saleType, Pageable pageable);

    @Modifying
    @Query("""
        update Listing l set l.stockQuantity = l.stockQuantity - :quantity
        where l.id = :id and l.active = true and l.stockQuantity >= :quantity
        """)
    int decrementStock(@Param("id") Long id, @Param("quantity") int quantity);
}