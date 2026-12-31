package com.p3ngSPA.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.p3ngSPA.backend.models.Cart;

import jakarta.persistence.LockModeType;

public interface CartRepository extends JpaRepository<Cart, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cart c where c.user.id = :userId")
    Optional<Cart> findForCheckout(@Param("userId") Long userId);

    // Safe even if two requests try to create the same user's cart at once.
    @Modifying
    @Query(value = "insert into cart (user_id) values (:userId) on conflict (user_id) do nothing",
            nativeQuery = true)
    void createIfMissing(@Param("userId") Long userId);
}
