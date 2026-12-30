package com.p3ngSPA.backend.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import com.p3ngSPA.backend.dto.ReviewRequest;
import com.p3ngSPA.backend.dto.ReviewResponse;
import com.p3ngSPA.backend.dto.ReviewUpdateRequest;
import com.p3ngSPA.backend.exception.GlobalExceptionHandler;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.SellerReviewService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ReviewControllerTests {
    private static final Long REVIEWER_ID = 301L;

    @Mock
    private SellerReviewService sellerReviewService;

    @InjectMocks
    private ReviewController reviewController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(reviewController)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        authenticateAs(REVIEWER_ID);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getMyReviewsReturnsReviewsForAuthenticatedReviewer() throws Exception {
        when(sellerReviewService.findReviewByReviewerId(REVIEWER_ID))
                .thenReturn(List.of(response()));

        mockMvc.perform(get("/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reviewId").value(21))
                .andExpect(jsonPath("$[0].authorId").value(REVIEWER_ID))
                .andExpect(jsonPath("$[0].sellerId").value(401));

        verify(sellerReviewService).findReviewByReviewerId(REVIEWER_ID);
    }

    @Test
    void createReviewUsesSellerPathAndAuthenticatedReviewer() throws Exception {
        when(sellerReviewService.createReview(eq(401L), eq(REVIEWER_ID), any(ReviewRequest.class)))
                .thenReturn(response());

        mockMvc.perform(post("/reviews/seller/401")
                        .contentType("application/json")
                        .content("{\"rating\":5,\"comment\":\"Excellent\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reviewId").value(21))
                .andExpect(jsonPath("$.rating").value(4));

        verify(sellerReviewService).createReview(eq(401L), eq(REVIEWER_ID), any(ReviewRequest.class));
    }

    @Test
    void createReviewRejectsOutOfRangeRating() throws Exception {
        mockMvc.perform(post("/reviews/seller/401")
                        .contentType("application/json")
                        .content("{\"rating\":6}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateReviewUsesAuthenticatedReviewerAndReturnsUpdatedReview() throws Exception {
        when(sellerReviewService.updateReview(
                eq(21L), eq(REVIEWER_ID), any(ReviewUpdateRequest.class)))
                .thenReturn(response());

        mockMvc.perform(patch("/reviews/21")
                        .contentType("application/json")
                        .content("{\"comment\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewId").value(21));

        verify(sellerReviewService).updateReview(
                eq(21L), eq(REVIEWER_ID), any(ReviewUpdateRequest.class));
    }

    @Test
    void deleteReviewReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/reviews/21"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(sellerReviewService).deleteReview(21L, REVIEWER_ID);
    }

    private static ReviewResponse response() {
        return new ReviewResponse(
                21L, REVIEWER_ID, "Reviewer", 401L, 4,
                "Excellent", Instant.parse("2026-12-30T12:00:00Z"));
    }

    private static void authenticateAs(Long userId) {
        User user = new User();
        user.setId(userId);
        user.setEmail("reviewer@example.com");
        user.setDisplayName("Reviewer");
        UserDetailsAdapter principal = new UserDetailsAdapter(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
