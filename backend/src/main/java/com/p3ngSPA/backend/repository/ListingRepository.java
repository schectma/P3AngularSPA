package com.p3ngSPA.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.p3ngSPA.backend.models.Listing;


public interface ListingRepository extends JpaRepository<Listing, Long>, JpaSpecificationExecutor<Listing> {

    // Page<Listing> findByProductIdAndActiveTrue(Long productId, Pageable pageable);
    // Page<Listing> findBySellerIdAndActiveTrue(Long sellerId, Pageable pageable);
    // Page<Listing> findByPriceBetweenAndActiveTrue(double minPrice, double maxPrice, Pageable pageable);
    // Page<Listing> findBySaleType(SaleTypeEnum saleType, Pageable pageable);
    void deleteByProductId(Long id);
}