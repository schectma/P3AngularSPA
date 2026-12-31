package com.p3ngSPA.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class SellerReviewServiceTests {
    @Mock
    private SellerReviewRepository sellerReviewRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SellerReviewService sellerReviewService;

    @Test
    void findReviewsMapsSellerAndReviewerReviewsToResponses() {
        SellerReview review = review(21L, 301L, 401L, 4, "Great seller");
        when(sellerReviewRepository.findAllBySeller_IdOrderByCreatedAtDesc(401L)).thenReturn(List.of(review));
        when(sellerReviewRepository.findAllByReviewer_IdOrderByCreatedAtDesc(301L)).thenReturn(List.of(review));

        ReviewResponse expected = response(21L, 301L, 401L, 4, "Great seller");
        assertEquals(List.of(expected), sellerReviewService.findReviewBySellerId(401L));
        assertEquals(List.of(expected), sellerReviewService.findReviewByReviewerId(301L));

        verify(sellerReviewRepository).findAllBySeller_IdOrderByCreatedAtDesc(401L);
        verify(sellerReviewRepository).findAllByReviewer_IdOrderByCreatedAtDesc(301L);
    }

    @Test
    void createReviewSavesReviewerSellerAndRequestFields() {
        User seller = user(401L);
        User reviewer = user(301L);
        when(userRepository.findById(401L)).thenReturn(Optional.of(seller));
        when(userRepository.findById(301L)).thenReturn(Optional.of(reviewer));
        when(sellerReviewRepository.existsByReviewer_IdAndSeller_Id(301L, 401L)).thenReturn(false);
        when(sellerReviewRepository.saveAndFlush(any(SellerReview.class))).thenAnswer(invocation -> {
            SellerReview saved = invocation.getArgument(0);
            saved.setId(21L);
            saved.setCreatedAt(Instant.parse("2026-12-30T12:00:00Z"));
            return saved;
        });

        ReviewResponse result = sellerReviewService.createReview(
                401L, 301L, new ReviewRequest(5, "Excellent"));

        assertEquals(response(21L, 301L, 401L, 5, "Excellent"), result);
        ArgumentCaptor<SellerReview> reviewCaptor = ArgumentCaptor.forClass(SellerReview.class);
        verify(sellerReviewRepository).saveAndFlush(reviewCaptor.capture());
        assertEquals(reviewer, reviewCaptor.getValue().getReviewer());
        assertEquals(seller, reviewCaptor.getValue().getSeller());
    }

    @Test
    void createReviewRejectsDuplicateReviewerSellerPair() {
        when(userRepository.findById(401L)).thenReturn(Optional.of(user(401L)));
        when(userRepository.findById(301L)).thenReturn(Optional.of(user(301L)));
        when(sellerReviewRepository.existsByReviewer_IdAndSeller_Id(301L, 401L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> sellerReviewService.createReview(401L, 301L, new ReviewRequest(5, null)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(sellerReviewRepository, never()).saveAndFlush(any(SellerReview.class));
    }

    @Test
    void createReviewRejectsSellerReviewingThemself() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> sellerReviewService.createReview(401L, 401L, new ReviewRequest(5, null)));

        assertEquals("A seller cannot review themselves", exception.getMessage());
        verify(userRepository, never()).findById(any());
        verify(sellerReviewRepository, never()).saveAndFlush(any(SellerReview.class));
    }

    @Test
    void createReviewThrowsWhenSellerDoesNotExist() {
        when(userRepository.findById(401L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> sellerReviewService.createReview(401L, 301L, new ReviewRequest(5, null)));
        verify(userRepository, never()).findById(301L);
    }

    @Test
    void updateReviewAllowsReviewerToPatchOnlyComment() {
        SellerReview review = review(21L, 301L, 401L, 4, "Old comment");
        when(sellerReviewRepository.findById(21L)).thenReturn(Optional.of(review));
        when(sellerReviewRepository.saveAndFlush(review)).thenReturn(review);

        ReviewResponse result = sellerReviewService.updateReview(
                21L, 301L, new ReviewUpdateRequest(null, "Updated comment"));

        assertEquals(response(21L, 301L, 401L, 4, "Updated comment"), result);
        verify(sellerReviewRepository).saveAndFlush(review);
    }

    @Test
    void updateReviewRejectsReviewerMismatchEvenForLargeIds() {
        SellerReview review = review(21L, 301L, 401L, 4, "Old comment");
        when(sellerReviewRepository.findById(21L)).thenReturn(Optional.of(review));

        assertThrows(ReviewerMismatchException.class,
                () -> sellerReviewService.updateReview(
                        21L, 302L, new ReviewUpdateRequest(5, null)));
        verify(sellerReviewRepository, never()).saveAndFlush(any(SellerReview.class));
    }

    @Test
    void updateReviewRequiresAtLeastOneField() {
        when(sellerReviewRepository.findById(21L))
                .thenReturn(Optional.of(review(21L, 301L, 401L, 4, "Old comment")));

        assertThrows(IllegalArgumentException.class,
                () -> sellerReviewService.updateReview(
                        21L, 301L, new ReviewUpdateRequest(null, null)));
        verify(sellerReviewRepository, never()).saveAndFlush(any(SellerReview.class));
    }

    @Test
    void updateReviewThrowsWhenReviewDoesNotExist() {
        when(sellerReviewRepository.findById(21L)).thenReturn(Optional.empty());

        assertThrows(ReviewNotFoundException.class,
                () -> sellerReviewService.updateReview(
                        21L, 301L, new ReviewUpdateRequest(5, null)));
    }

    @Test
    void deleteReviewDeletesReviewOwnedByReviewer() {
        SellerReview review = review(21L, 301L, 401L, 4, "Comment");
        when(sellerReviewRepository.findById(21L)).thenReturn(Optional.of(review));

        sellerReviewService.deleteReview(21L, 301L);

        verify(sellerReviewRepository).delete(review);
    }

    @Test
    void deleteReviewRejectsDifferentReviewer() {
        SellerReview review = review(21L, 301L, 401L, 4, "Comment");
        when(sellerReviewRepository.findById(21L)).thenReturn(Optional.of(review));

        assertThrows(ReviewerMismatchException.class,
                () -> sellerReviewService.deleteReview(21L, 302L));
        verify(sellerReviewRepository, never()).delete(any(SellerReview.class));
    }

    private static ReviewResponse response(
            Long reviewId, Long reviewerId, Long sellerId, Integer rating, String comment) {
        return new ReviewResponse(
                reviewId, reviewerId, "Reviewer " + reviewerId, sellerId,
                rating, comment, Instant.parse("2026-12-30T12:00:00Z"));
    }

    private static SellerReview review(
            Long reviewId, Long reviewerId, Long sellerId, Integer rating, String comment) {
        SellerReview review = new SellerReview();
        review.setId(reviewId);
        review.setReviewer(user(reviewerId));
        review.setSeller(user(sellerId));
        review.setRating(rating);
        review.setComment(comment);
        review.setCreatedAt(Instant.parse("2026-12-30T12:00:00Z"));
        return review;
    }

    private static User user(Long id) {
        User user = new User();
        user.setId(id);
        user.setDisplayName("Reviewer " + id);
        return user;
    }
}
