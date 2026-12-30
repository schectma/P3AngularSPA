package com.p3ngSPA.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.p3ngSPA.backend.models.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);

    @Query("""
            select distinct o from Order o join o.items i
            where i.listing.seller.id = :sellerId
            order by o.createdAt desc
            """)
    List<Order> findSoldBy(@Param("sellerId") Long sellerId);

    @Query("""
            select distinct o from Order o
            left join o.items i left join i.listing l
            where o.buyer.id = :userId or l.seller.id = :userId
            order by o.createdAt desc
            """)
    List<Order> findAllInvolving(@Param("userId") Long userId);
}
