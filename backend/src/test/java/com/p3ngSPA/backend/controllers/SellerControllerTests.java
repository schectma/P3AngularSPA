package com.p3ngSPA.backend.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import com.p3ngSPA.backend.dto.ListingSummary;
import com.p3ngSPA.backend.dto.ReviewResponse;
import com.p3ngSPA.backend.exception.GlobalExceptionHandler;
import com.p3ngSPA.backend.models.ConditionEnum;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.services.ListingService;
import com.p3ngSPA.backend.services.SellerReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;

@ExtendWith(MockitoExtension.class)
class SellerControllerTests {
    private static final Long SELLER_ID = 401L;

    @Mock
    private SellerReviewService sellerReviewService;

    @Mock
    private ListingService listingService;

    @InjectMocks
    private SellerController sellerController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(sellerController)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getSellerReviewsReturnsReviewsForRequestedSeller() throws Exception {
        when(sellerReviewService.findReviewBySellerId(SELLER_ID))
                .thenReturn(List.of(new ReviewResponse(
                        21L, 301L, "Reviewer 301", SELLER_ID, 5, "Excellent",
                        Instant.parse("2026-12-30T12:00:00Z"))));

        mockMvc.perform(get("/sellers/401/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reviewId").value(21))
                .andExpect(jsonPath("$[0].reviewerName").value("Reviewer 301"))
                .andExpect(jsonPath("$[0].sellerId").value(SELLER_ID));

        verify(sellerReviewService).findReviewBySellerId(SELLER_ID);
    }

    @Test
    void getSellerListingsFiltersBySellerAndReturnsPage() throws Exception {
        ListingSummary summary = new ListingSummary(
                7L, "Used book", ConditionEnum.USED, 12.5, "Novel", null, SaleTypeEnum.FIXED, 2);
        when(listingService.findListings(
                any(), any(), eq(SELLER_ID), any(), any(), any(), any(), any(), any(Pageable.class)))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(8);
                    return new PageImpl<>(List.of(summary), pageable, 1);
                });

        mockMvc.perform(get("/sellers/401/listings")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.content[0].name").value("Used book"));

        verify(listingService).findListings(
                any(), any(), eq(SELLER_ID), any(), any(), any(), any(), any(), any(Pageable.class));
    }
}
