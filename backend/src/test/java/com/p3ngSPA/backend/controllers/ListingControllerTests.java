package com.p3ngSPA.backend.controllers;

import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.p3ngSPA.backend.dto.BidResponse;
import com.p3ngSPA.backend.dto.ListingSummary;
import com.p3ngSPA.backend.exception.GlobalExceptionHandler;
import com.p3ngSPA.backend.exception.ListingNotFoundException;
import com.p3ngSPA.backend.models.ConditionEnum;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.Product;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.ListingService;

@ExtendWith(MockitoExtension.class)
class ListingControllerTests {
    @Mock
    private ListingService listingService;

    @InjectMocks
    private ListingController listingController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
	mockMvc = MockMvcBuilders.standaloneSetup(listingController)
		.setCustomArgumentResolvers(
			new PageableHandlerMethodArgumentResolver(),
			new AuthenticationPrincipalArgumentResolver())
		.setControllerAdvice(new GlobalExceptionHandler())
		.build();
	authenticateAs(4L);
    }

    @AfterEach
    void clearSecurityContext() {
	SecurityContextHolder.clearContext();
    }

    private void authenticateAs(Long userId) {
	User user = new User();
	user.setId(userId);
	user.setEmail("user" + userId + "@example.com");
	user.setDisplayName("user");
	UserDetailsAdapter principal = new UserDetailsAdapter(user);
	SecurityContextHolder.getContext().setAuthentication(
		new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @Test
    void getListingsReturnsPagedSummariesAndForwardsFilters() throws Exception {
        ListingSummary summary = summary(7L, "Used book");
        Page<ListingSummary> results = new PageImpl<>(List.of(summary), PageRequest.of(0, 20), 1);
        when(listingService.findListings(
                org.mockito.ArgumentMatchers.eq(true),
                org.mockito.ArgumentMatchers.eq(3L),
                org.mockito.ArgumentMatchers.eq(2L),
                org.mockito.ArgumentMatchers.eq(4L),
                org.mockito.ArgumentMatchers.eq(2.0),
                org.mockito.ArgumentMatchers.eq(30.0),
                org.mockito.ArgumentMatchers.eq("book"),
                org.mockito.ArgumentMatchers.eq(SaleTypeEnum.FIXED),
                org.mockito.ArgumentMatchers.eq(ConditionEnum.USED),
                any(Pageable.class))).thenReturn(results);

        mockMvc.perform(get("/listings")
                        .param("isActive", "true")
                        .param("productId", "3")
                        .param("categoryId", "2")
                        .param("sellerId", "4")
                        .param("minPrice", "2")
                        .param("maxPrice", "30")
                        .param("query", "book")
                        .param("saleType", "FIXED")
                        .param("condition", "USED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(7))
                .andExpect(jsonPath("$.content[0].name").value("Used book"));

        verify(listingService).findListings(
                org.mockito.ArgumentMatchers.eq(true),
                org.mockito.ArgumentMatchers.eq(3L),
                org.mockito.ArgumentMatchers.eq(2L),
                org.mockito.ArgumentMatchers.eq(4L),
                org.mockito.ArgumentMatchers.eq(2.0),
                org.mockito.ArgumentMatchers.eq(30.0),
                org.mockito.ArgumentMatchers.eq("book"),
                org.mockito.ArgumentMatchers.eq(SaleTypeEnum.FIXED),
                org.mockito.ArgumentMatchers.eq(ConditionEnum.USED),
                any(Pageable.class));
    }

    @Test
    void createListingReturnsCreatedSummary() throws Exception {
	when(listingService.createNewListing(any(), org.mockito.ArgumentMatchers.eq(4L)))
		.thenReturn(summary(7L, "Used book"));

	mockMvc.perform(post("/listings")
			.contentType("application/json")
			.content("{\"productId\":3,\"name\":\"Used book\",\"price\":12.5,"
				+ "\"stockQuantity\":2,\"condition\":\"used\",\"saleType\":\"fixed\"}"))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.id").value(7))
		.andExpect(jsonPath("$.name").value("Used book"));
    }

    @Test
    void getListingByIdReturnsListing() throws Exception {
	when(listingService.findListById(7L)).thenReturn(listing());

	mockMvc.perform(get("/listings/7"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.id").value(7))
		.andExpect(jsonPath("$.name").value("Used book"));
    }

    @Test
    void replaceListingReturnsUpdatedSummary() throws Exception {
	when(listingService.replaceListing(
		org.mockito.ArgumentMatchers.eq(7L), any(), org.mockito.ArgumentMatchers.eq(4L)))
		.thenReturn(summary(7L, "Updated book"));

	mockMvc.perform(put("/listings/7")
			.contentType("application/json")
			.content("{\"productId\":3,\"name\":\"Updated book\",\"price\":15,"
				+ "\"stockQuantity\":1,\"condition\":\"used\",\"saleType\":\"fixed\"}"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.name").value("Updated book"));
    }

    @Test
    void deleteListingReturnsNoContent() throws Exception {
	mockMvc.perform(delete("/listings/7"))
		.andExpect(status().isNoContent())
		.andExpect(content().string(""));

	verify(listingService).deleteListing(7L, 4L);
    }

    @Test
    void placeBidReturnsCreatedBid() throws Exception {
	authenticateAs(5L);

	BidResponse response = new BidResponse(
	    10L,
	    7L,
	    5L,
	    15.0,
	    OffsetDateTime.parse("2026-12-29T19:00:00Z")
	);

	when(listingService.placeBid(7L, 5L, 15.0)).thenReturn(response);

	mockMvc.perform(post("/listings/7/bids")
		.contentType("application/json")
		.content("{\"amount\":15.0}"))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.bidId").value(10))
		.andExpect(jsonPath("$.listingId").value(7))
		.andExpect(jsonPath("$.bidderId").value(5))
		.andExpect(jsonPath("$.amount").value(15.0));

	verify(listingService).placeBid(7L, 5L, 15.0);
    }

        @Test
        void getListingsWithoutIsActiveReturnsBothActiveAndInactiveListings() throws Exception {
        Page<ListingSummary> results = new PageImpl<>(
                List.of(
                        summary(7L, "Active book"),
                        new ListingSummary(
                                8L, "Inactive book", ConditionEnum.USED,
                                12.5, "Novel", null, SaleTypeEnum.FIXED, 10, false)
                ),
                PageRequest.of(0, 20),
                2
        );

        when(listingService.findListings(
                org.mockito.ArgumentMatchers.isNull(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)
        )).thenReturn(results);

        mockMvc.perform(get("/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].isActive").value(true))
                .andExpect(jsonPath("$.content[1].isActive").value(false));

        verify(listingService).findListings(
                org.mockito.ArgumentMatchers.isNull(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)
        );
        }

        @Test
        void getListingsWithIsActiveTrueReturnsOnlyActiveListings() throws Exception {
        Page<ListingSummary> results = new PageImpl<>(
                List.of(summary(7L, "Active book")),
                PageRequest.of(0, 20),
                1
        );

        when(listingService.findListings(
                org.mockito.ArgumentMatchers.eq(true),
                any(), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)
        )).thenReturn(results);

        mockMvc.perform(get("/listings").param("isActive", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].isActive").value(true));

        verify(listingService).findListings(
                org.mockito.ArgumentMatchers.eq(true),
                any(), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)
        );
        }

        @Test
        void getListingsWithIsActiveFalseReturnsOnlyInactiveListings() throws Exception {
        ListingSummary inactive = new ListingSummary(
                8L, "Inactive book", ConditionEnum.USED,
                12.5, "Novel", null, SaleTypeEnum.FIXED, 10, false
        );

        Page<ListingSummary> results = new PageImpl<>(
                List.of(inactive),
                PageRequest.of(0, 20),
                1
        );

        when(listingService.findListings(
                org.mockito.ArgumentMatchers.eq(false),
                any(), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)
        )).thenReturn(results);

        mockMvc.perform(get("/listings").param("isActive", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].isActive").value(false));

        verify(listingService).findListings(
                org.mockito.ArgumentMatchers.eq(false),
                any(), any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)
        );
    }

    private static ListingSummary summary(Long id, String name) {
        return new ListingSummary(id, name, ConditionEnum.USED, 12.5, "Novel", null, SaleTypeEnum.FIXED, 10, true);
    }

    private static Listing listing() {
	Product product = new Product();
	product.setId(3L);
	product.setName("Novel");
	User seller = new User();
	seller.setId(4L);
	seller.setDisplayName("seller");
	Listing listing = new Listing();
	listing.setId(7L);
	listing.setName("Used book");
	listing.setProduct(product);
	listing.setSeller(seller);
	listing.setCondition(ConditionEnum.USED);
	listing.setPrice(12.5);
	listing.setStockQuantity(2);
	listing.setSaleType(SaleTypeEnum.FIXED);
	listing.setActive(true);
	return listing;
    }

	@Test
	void getBidsReturnsBidHistory() throws Exception {

		BidResponse higherBid = new BidResponse(
				11L,
				7L,
				6L,
				120.0,
				OffsetDateTime.parse("2026-12-29T19:10:00Z")
		);

		BidResponse lowerBid = new BidResponse(
				10L,
				7L,
				5L,
				100.0,
				OffsetDateTime.parse("2026-12-29T19:05:00Z")
		);

		when(listingService.getBids(7L))
				.thenReturn(List.of(higherBid, lowerBid));

		mockMvc.perform(get("/listings/7/bids"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bids.length()").value(2))
				.andExpect(jsonPath("$.bids[0].bidId").value(11))
				.andExpect(jsonPath("$.bids[0].amount").value(120.0))
				.andExpect(jsonPath("$.bids[1].bidId").value(10))
				.andExpect(jsonPath("$.bids[1].amount").value(100.0));

		verify(listingService).getBids(7L);
	}

	@Test
	void getBidsReturnsEmptyArrayWhenNoBidsExist() throws Exception {

		when(listingService.getBids(7L))
				.thenReturn(List.of());

		mockMvc.perform(get("/listings/7/bids"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.bids").isArray())
				.andExpect(jsonPath("$.bids.length()").value(0));

		verify(listingService).getBids(7L);
	}

	@Test
	void getBidsReturnsNotFoundWhenListingDoesNotExist() throws Exception {

		when(listingService.getBids(99L))
				.thenThrow(new ListingNotFoundException(99L));

		mockMvc.perform(get("/listings/99/bids"))
				.andExpect(status().isNotFound());

		verify(listingService).getBids(99L);
	}
}
