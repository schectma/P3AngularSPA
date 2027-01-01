package com.p3ngSPA.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.p3ngSPA.backend.models.Bid;

public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findByListingIdOrderByAmountDesc(Long listingId);

    boolean existsByListingId(Long listingId);
}
