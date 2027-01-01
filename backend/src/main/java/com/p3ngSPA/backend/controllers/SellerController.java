package com.p3ngSPA.backend.controllers;

import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.p3ngSPA.backend.dto.ListingSummary;
import com.p3ngSPA.backend.dto.ReviewResponse;
import com.p3ngSPA.backend.services.ListingService;
import com.p3ngSPA.backend.services.SellerReviewService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/sellers/{sellerId}")
@RequiredArgsConstructor
public class SellerController {
    private final SellerReviewService sellerReviewService;
    private final ListingService listingService;

    @GetMapping("/reviews")
    public ResponseEntity<List<ReviewResponse>> getSellerReviews(@PathVariable Long sellerId) {
        return ResponseEntity.ok(sellerReviewService.findReviewBySellerId(sellerId));
    }

    @GetMapping("/listings")
    public ResponseEntity<Page<ListingSummary>> getSellerListings(
            @PathVariable Long sellerId,
            @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(listingService.findListings(
            true,null, null, sellerId, null, null, null, null, null, pageable));
    }
}
