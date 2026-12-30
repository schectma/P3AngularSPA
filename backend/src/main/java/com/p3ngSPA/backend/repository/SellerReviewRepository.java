package com.p3ngSPA.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.p3ngSPA.backend.models.SellerReview;

public interface SellerReviewRepository extends JpaRepository<SellerReview, Long>{

    List<SellerReview> findAllBySeller_Id(Long sellerId);

    List<SellerReview> findAllByReviewer_Id(Long reviewerId);

    boolean existsByReviewer_IdAndSeller_Id(Long reviewerId, Long sellerId);
}
