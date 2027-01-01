package com.p3ngSPA.backend.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.data.domain.Sort;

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
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reviewId").value(21))
                .andExpect(jsonPath("$[0].reviewerName").value("Reviewer 301"))
                .andExpect(jsonPath("$[0].sellerId").value(SELLER_ID));

        verify(sellerReviewService).findReviewBySellerId(SELLER_ID);
    }

    @Test
    void getSellerListingsFiltersBySellerAndReturnsPage() throws Exception {
    ListingSummary summary = new ListingSummary(
            7L, "Used book", ConditionEnum.USED, 12.5, "Novel", null, SaleTypeEnum.FIXED, 2, true);
    when(listingService.findListings(
            eq(true), isNull(), isNull(), eq(SELLER_ID), isNull(), isNull(),
            isNull(), isNull(), isNull(), any(Pageable.class)))
            .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(9);
                    return new PageImpl<>(List.of(summary), pageable, 6);
            });

    mockMvc.perform(get("/sellers/401/listings")
                    .param("page", "1")
                    .param("size", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].id").value(7))
            .andExpect(jsonPath("$.content[0].name").value("Used book"));

    verify(listingService).findListings(
            eq(true), isNull(), isNull(), eq(SELLER_ID), isNull(), isNull(),
            isNull(), isNull(), isNull(), eq(PageRequest.of(1, 5, Sort.by("id"))));
    }
}
