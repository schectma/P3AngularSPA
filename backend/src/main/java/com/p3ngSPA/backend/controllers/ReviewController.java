package com.p3ngSPA.backend.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.p3ngSPA.backend.dto.ReviewRequest;
import com.p3ngSPA.backend.dto.ReviewResponse;
import com.p3ngSPA.backend.dto.ReviewUpdateRequest;
import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.SellerReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/reviews")
public class ReviewController {
    private final SellerReviewService sellerReviewService;

    @GetMapping
    public ResponseEntity<List<ReviewResponse>> getMyReviews(
            @AuthenticationPrincipal UserDetailsAdapter userDetails) {
        return ResponseEntity.ok(sellerReviewService.findReviewByReviewerId(userDetails.getId()));
    }

    @PostMapping("/seller/{sellerId}")
    public ResponseEntity<ReviewResponse> createReview(
            @PathVariable Long sellerId,
            @Valid @RequestBody ReviewRequest request,
            @AuthenticationPrincipal UserDetailsAdapter userDetails) {
        ReviewResponse created = sellerReviewService.createReview(sellerId, userDetails.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{reviewId}")
    public ResponseEntity<ReviewResponse> updateReview(
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewUpdateRequest request,
            @AuthenticationPrincipal UserDetailsAdapter userDetails) {
        return ResponseEntity.ok(sellerReviewService.updateReview(reviewId, userDetails.getId(), request));
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Void> deleteReview(
            @PathVariable Long reviewId,
            @AuthenticationPrincipal UserDetailsAdapter userDetails) {
        sellerReviewService.deleteReview(reviewId, userDetails.getId());
        return ResponseEntity.noContent().build();
    }
}
