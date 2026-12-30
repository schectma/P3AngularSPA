package com.p3ngSPA.backend.dto;

import java.time.Instant;

import com.p3ngSPA.backend.models.SellerReview;

public record ReviewResponse(
    Long reviewId,
    Long authorId,
    Long sellerId,
    Integer rating,
    String comment,
    Instant createdAt
) {
    public static ReviewResponse from(SellerReview review) {
        return new ReviewResponse(
            review.getId(),
            review.getReviewer().getId(),
            review.getSeller().getId(),
            review.getRating(),
            review.getComment(),
            review.getCreatedAt()
        );
    }
}
