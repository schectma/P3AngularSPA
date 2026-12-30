package com.p3ngSPA.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.p3ngSPA.backend.models.Bid;

public interface BidRepository extends JpaRepository<Bid, Long> {
}
