package com.p3ngSPA.backend.services;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.dto.ReviewRequest;
import com.p3ngSPA.backend.dto.ReviewResponse;
import com.p3ngSPA.backend.dto.ReviewUpdateRequest;
import com.p3ngSPA.backend.exception.ReviewNotFoundException;
import com.p3ngSPA.backend.exception.ReviewerMismatchException;
import com.p3ngSPA.backend.exception.UserNotFoundException;
import com.p3ngSPA.backend.models.SellerReview;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.SellerReviewRepository;
import com.p3ngSPA.backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerReviewService {
    private final SellerReviewRepository sellerReviewRepository;
    private final UserRepository userRepository;

    public List<ReviewResponse> findReviewBySellerId(Long sellerId){
        return sellerReviewRepository.findAllBySeller_IdOrderByCreatedAtDesc(sellerId).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    public List<ReviewResponse> findReviewByReviewerId(Long reviewerId){
        return sellerReviewRepository.findAllByReviewer_IdOrderByCreatedAtDesc(reviewerId).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Transactional
    public ReviewResponse createReview(Long sellerId, Long reviewerId, ReviewRequest req){
        if (sellerId.equals(reviewerId))
            throw new IllegalArgumentException("A seller cannot review themselves");

        User seller = userRepository.findById(sellerId)
                    .orElseThrow(() -> new UserNotFoundException(sellerId));
        User reviewer = userRepository.findById(reviewerId)
                    .orElseThrow(() -> new UserNotFoundException(reviewerId));

        if (sellerReviewRepository.existsByReviewer_IdAndSeller_Id(reviewerId, sellerId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this seller");
        
        SellerReview review = new SellerReview();
        review.setSeller(seller);
        review.setReviewer(reviewer);
        review.setRating(req.rating());
        review.setComment(req.comment());

        SellerReview saved = sellerReviewRepository.saveAndFlush(review);
        return ReviewResponse.from(saved);
    }

    @Transactional
    public ReviewResponse updateReview(Long id, Long reviewerId, ReviewUpdateRequest req){
        SellerReview review = sellerReviewRepository.findById(id)
                            .orElseThrow(() -> new ReviewNotFoundException(id));

        if(!review.getReviewer().getId().equals(reviewerId))
            throw new ReviewerMismatchException();

        if (req.rating() == null && req.comment() == null)
            throw new IllegalArgumentException("At least one review field must be provided");

        if (req.rating() != null)
            review.setRating(req.rating());
        if (req.comment() != null)
            review.setComment(req.comment());

        SellerReview saved = sellerReviewRepository.saveAndFlush(review);
        return ReviewResponse.from(saved);
    }

    @Transactional
    public void deleteReview(Long id, Long reviewerId){
        SellerReview review = sellerReviewRepository.findById(id)
                            .orElseThrow(() -> new ReviewNotFoundException(id));

        if(!review.getReviewer().getId().equals(reviewerId))
            throw new ReviewerMismatchException();
        
        sellerReviewRepository.delete(review);
    }
}
