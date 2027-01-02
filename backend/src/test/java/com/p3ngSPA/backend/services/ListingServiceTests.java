package com.p3ngSPA.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import com.p3ngSPA.backend.dto.BidResponse;
import com.p3ngSPA.backend.dto.ListingRequest;
import com.p3ngSPA.backend.dto.ListingSummary;
import com.p3ngSPA.backend.exception.IllegalAuctionEndTimeException;
import com.p3ngSPA.backend.exception.InvalidAuctionEndTimeException;
import com.p3ngSPA.backend.exception.ListingNotFoundException;
import com.p3ngSPA.backend.exception.NotEnoughStockException;
import com.p3ngSPA.backend.exception.ProductNotFoundException;
import com.p3ngSPA.backend.exception.UserNotFoundException;
import com.p3ngSPA.backend.exception.UserNotMatchSellerException;
import com.p3ngSPA.backend.models.Bid;
import com.p3ngSPA.backend.models.ConditionEnum;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.Product;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.BidRepository;
import com.p3ngSPA.backend.repository.ListingRepository;
import com.p3ngSPA.backend.repository.ProductRepository;
import com.p3ngSPA.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ListingServiceTests {
    @Mock
    private ListingRepository listingRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ListingService listingService;

    @Mock
    private BidRepository bidRepository;

    @Test
    void findListingsMapsRepositoryPageToSummaries() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by("id"));
        Listing listing = listing(7L, "Used book", product(3L, "Novel"), user(4L, "seller"));
        when(listingRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Listing>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(listing), pageable, 1));

        Page<ListingSummary> results = listingService.findListings(
                true, 3L, 2L, 4L, 1.0, 20.0, "book",
                SaleTypeEnum.FIXED, ConditionEnum.USED, pageable);

        assertEquals(1, results.getTotalElements());
        assertEquals(7L, results.getContent().get(0).getId());
        assertEquals("Used book", results.getContent().get(0).getName());
        assertEquals("Novel", results.getContent().get(0).getProductName());
        verify(listingRepository).findAll(
                org.mockito.ArgumentMatchers.<Specification<Listing>>any(), eq(pageable));
    }

    @Test
    void findListByIdThrowsWhenMissing() {
        when(listingRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ListingNotFoundException.class, () -> listingService.findListById(42L));
    }

    @Test
    void findListByIdReturnsListing() {
        Listing expected = listing(7L, "Used book", product(3L, "Novel"), user(4L, "seller"));
        when(listingRepository.findById(7L)).thenReturn(Optional.of(expected));

        assertSame(expected, listingService.findListById(7L));
    }

    @Test
    void createNewListingTrimsTextAndReturnsSummary() {
        Product product = product(3L, "Novel");
        User seller = user(4L, "seller");
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));
        when(userRepository.findById(4L)).thenReturn(Optional.of(seller));
        when(listingRepository.saveAndFlush(any(Listing.class))).thenAnswer(invocation -> {
            Listing saved = invocation.getArgument(0);
            saved.setId(7L);
            return saved;
        });

        ListingSummary result = listingService.createNewListing(
                request(SaleTypeEnum.FIXED, null, "  Used book  ", "  A description  "), 4L);

        assertEquals(7L, result.getId());
        assertEquals("Used book", result.getName());
        ArgumentCaptor<Listing> savedListing = ArgumentCaptor.forClass(Listing.class);
        verify(listingRepository).saveAndFlush(savedListing.capture());
        assertEquals("A description", savedListing.getValue().getDescription());
        assertEquals(2, savedListing.getValue().getStockQuantity());
        assertEquals(12.5, savedListing.getValue().getPrice());
    }

    @Test
    void createNewListingRejectsAuctionWithoutFutureEndTime() {
        assertThrows(InvalidAuctionEndTimeException.class,
                () -> listingService.createNewListing(
                        request(SaleTypeEnum.AUCTION, null, "Listing", null), 4L));
    }

    @Test
    void createNewListingRejectsEndTimeForFixedSale() {
        OffsetDateTime future = OffsetDateTime.now().plusDays(1);

        assertThrows(IllegalAuctionEndTimeException.class,
                () -> listingService.createNewListing(
                        request(SaleTypeEnum.FIXED, future, "Listing", null), 4L));
    }

    @Test
    void createNewListingThrowsWhenProductIsMissing() {
        when(productRepository.findById(3L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class,
                () -> listingService.createNewListing(
                        request(SaleTypeEnum.FIXED, null, "Listing", null), 4L));
    }

    @Test
    void createNewListingThrowsWhenSellerIsMissing() {
        when(productRepository.findById(3L)).thenReturn(Optional.of(product(3L, "Novel")));
        when(userRepository.findById(4L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> listingService.createNewListing(
                        request(SaleTypeEnum.FIXED, null, "Listing", null), 4L));
    }

    @Test
    void replaceListingUpdatesFieldsAndPreservesCurrentSeller() {
        User originalSeller = user(4L, "seller");
        Product originalProduct = product(2L, "Old product");
        Product replacementProduct = product(3L, "Novel");
        Listing existing = listing(7L, "Old listing", originalProduct, originalSeller);
        when(listingRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(productRepository.findById(3L)).thenReturn(Optional.of(replacementProduct));
        when(listingRepository.saveAndFlush(existing)).thenReturn(existing);

        ListingSummary result = listingService.replaceListing(
                7L, request(SaleTypeEnum.FIXED, null, "  New listing  ", null), 4L);

        assertEquals(7L, result.getId());
        assertEquals("New listing", existing.getName());
        assertSame(replacementProduct, existing.getProduct());
        assertSame(originalSeller, existing.getSeller());
    }

    @Test
    void replaceListingThrowsWhenMissing() {
        when(listingRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ListingNotFoundException.class,
                () -> listingService.replaceListing(
                        42L, request(SaleTypeEnum.FIXED, null, "Listing", null), 4L));
    }

    @Test
    void replaceListingRejectsDifferentUser() {
        Listing existing = listing(7L, "Old listing", product(2L, "Old product"), user(4L, "seller"));
        when(listingRepository.findById(7L)).thenReturn(Optional.of(existing));

        assertThrows(UserNotMatchSellerException.class, () -> listingService.replaceListing(
                7L, request(SaleTypeEnum.FIXED, null, "New listing", null), 5L));
        verify(listingRepository, never()).saveAndFlush(any(Listing.class));
    }

    @Test
    void deleteListingDeletesExistingListingOwnedByUser() {
        Listing existing = listing(7L, "Used book", product(3L, "Novel"), user(4L, "seller"));
        when(listingRepository.findById(7L)).thenReturn(Optional.of(existing));

        listingService.deleteListing(7L, 4L);

        verify(listingRepository).deleteById(7L);
    }

    @Test
    void deleteListingThrowsWhenMissing() {
        when(listingRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ListingNotFoundException.class, () -> listingService.deleteListing(42L, 4L));
    }

    @Test
    void deleteListingRejectsDifferentUser() {
        Listing existing = listing(7L, "Used book", product(3L, "Novel"), user(4L, "seller"));
        when(listingRepository.findById(7L)).thenReturn(Optional.of(existing));

        assertThrows(UserNotMatchSellerException.class, () -> listingService.deleteListing(7L, 5L));
        verify(listingRepository, never()).deleteById(7L);
    }

    @Test
    void decreaseListingStockSubtractsQuantityAndSavesListing() {
        Listing existing = listing(7L, "Used book", product(3L, "Novel"), user(4L, "seller"));
        existing.setStockQuantity(5);
        when(listingRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(listingRepository.saveAndFlush(existing)).thenReturn(existing);

        ListingSummary result = listingService.decreaseListingStock(7L, 2);

        assertEquals(3, existing.getStockQuantity());
        assertEquals(3, result.getStockQuantity());
        verify(listingRepository).saveAndFlush(existing);
    }

    @Test
    void decreaseListingStockRejectsQuantityGreaterThanAvailableStock() {
        Listing existing = listing(7L, "Used book", product(3L, "Novel"), user(4L, "seller"));
        existing.setStockQuantity(1);
        when(listingRepository.findById(7L)).thenReturn(Optional.of(existing));

        assertThrows(NotEnoughStockException.class,
                () -> listingService.decreaseListingStock(7L, 2));
        assertEquals(1, existing.getStockQuantity());
        verify(listingRepository, never()).saveAndFlush(any(Listing.class));
    }

    @Test
    void placeBidUpdatesAuctionPriceAndSavesListing() {
        Listing auction = listing(7L, "Auction listing", product(3L, "Novel"), user(4L, "seller"));
        auction.setSaleType(SaleTypeEnum.AUCTION);
        auction.setAuctionEndsAt(OffsetDateTime.now().plusDays(1));
        auction.setActive(true);
        when(listingRepository.findById(7L)).thenReturn(Optional.of(auction));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user(5L, "bidder")));
        when(bidRepository.saveAndFlush(any(Bid.class)))
            .thenAnswer(invocation -> {
                Bid bid = invocation.getArgument(0);
                bid.setId(10L);
                return bid;
            });

        BidResponse result = listingService.placeBid(7L, 5L, 15.0);

        assertEquals(15.0, auction.getPrice());
        assertEquals(10L, result.bidId());
        assertEquals(7L, result.listingId());
        assertEquals(5L, result.bidderId());
        assertEquals(15.0, result.amount());
        assertNotNull(result.createdAt());

        verify(listingRepository).saveAndFlush(auction);
        verify(bidRepository).saveAndFlush(any(Bid.class));
    }

    private static ListingRequest request(
            SaleTypeEnum saleType, OffsetDateTime auctionEndsAt, String name, String description) {
        return new ListingRequest(
                3L, name, description, 12.5, 2, null, ConditionEnum.USED, saleType, auctionEndsAt);
    }

    private static Product product(Long id, String name) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        return product;
    }

    private static User user(Long id, String displayName) {
        User user = new User();
        user.setId(id);
        user.setDisplayName(displayName);
        return user;
    }

    private static Listing listing(Long id, String name, Product product, User seller) {
        Listing listing = new Listing();
        listing.setId(id);
        listing.setName(name);
        listing.setProduct(product);
        listing.setSeller(seller);
        listing.setCondition(ConditionEnum.USED);
        listing.setPrice(12.5);
        listing.setSaleType(SaleTypeEnum.FIXED);
        return listing;
    }

    @Test
    void getBidsReturnsBidsInDescendingAmountOrder() {

        Listing listing = listing(
                7L,
                "Auction listing",
                product(3L, "Novel"),
                user(4L, "seller")
        );

        Bid lowerBid = new Bid();
        lowerBid.setId(10L);
        lowerBid.setListing(listing);
        lowerBid.setBidder(user(5L, "bidder1"));
        lowerBid.setAmount(100.0);
        lowerBid.setCreatedAt(OffsetDateTime.now().minusMinutes(5));

        Bid higherBid = new Bid();
        higherBid.setId(11L);
        higherBid.setListing(listing);
        higherBid.setBidder(user(6L, "bidder2"));
        higherBid.setAmount(120.0);
        higherBid.setCreatedAt(OffsetDateTime.now());

        when(listingRepository.existsById(7L))
                .thenReturn(true);

        when(bidRepository.findByListingIdOrderByAmountDesc(7L))
                .thenReturn(List.of(higherBid, lowerBid));

        List<BidResponse> result = listingService.getBids(7L);

        assertEquals(2, result.size());

        assertEquals(120.0, result.get(0).amount());
        assertEquals(100.0, result.get(1).amount());

        assertEquals(11L, result.get(0).bidId());
        assertEquals(10L, result.get(1).bidId());

        verify(bidRepository)
                .findByListingIdOrderByAmountDesc(7L);
    }

    @Test
    void getBidsReturnsEmptyListWhenNoBidsExist() {

        when(listingRepository.existsById(7L))
                .thenReturn(true);

        when(bidRepository.findByListingIdOrderByAmountDesc(7L))
                .thenReturn(List.of());

        List<BidResponse> result = listingService.getBids(7L);

        assertTrue(result.isEmpty());

        verify(bidRepository)
                .findByListingIdOrderByAmountDesc(7L);
    }

    @Test
    void getBidsThrowsWhenListingDoesNotExist() {

        when(listingRepository.existsById(99L))
                .thenReturn(false);

        assertThrows(
                ListingNotFoundException.class,
                () -> listingService.getBids(99L)
        );

        verify(bidRepository, never())
                .findByListingIdOrderByAmountDesc(99L);
    }

    @Test
    void replaceListingRejectsAuctionWithBids() {
        Listing auction = listing(
                7L,
                "Auction listing",
                product(3L, "Novel"),
                user(4L, "seller")
        );

        auction.setSaleType(SaleTypeEnum.AUCTION);
        auction.setAuctionEndsAt(OffsetDateTime.now().plusDays(1));

        when(listingRepository.findById(7L))
                .thenReturn(Optional.of(auction));

        when(bidRepository.existsByListingId(7L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> listingService.replaceListing(
                        7L,
                        request(
                                SaleTypeEnum.AUCTION,
                                OffsetDateTime.now().plusDays(1),
                                "Updated auction",
                                null
                        ),
                        4L
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Auction listing", auction.getName());

        verify(bidRepository).existsByListingId(7L);
        verify(listingRepository, never()).saveAndFlush(any(Listing.class));
    }

    @Test
    void replaceListingAllowsAuctionWithoutBids() {
        Listing auction = listing(
                7L,
                "Auction listing",
                product(3L, "Novel"),
                user(4L, "seller")
        );

        auction.setSaleType(SaleTypeEnum.AUCTION);
        auction.setAuctionEndsAt(OffsetDateTime.now().plusDays(1));

        when(listingRepository.findById(7L))
                .thenReturn(Optional.of(auction));

        when(bidRepository.existsByListingId(7L))
                .thenReturn(false);

        when(productRepository.findById(3L))
                .thenReturn(Optional.of(product(3L, "Novel")));

        when(listingRepository.saveAndFlush(auction))
                .thenReturn(auction);

        listingService.replaceListing(
                7L,
                request(
                        SaleTypeEnum.AUCTION,
                        OffsetDateTime.now().plusDays(1),
                        "Updated auction",
                        null
                ),
                4L
        );

        assertEquals("Updated auction", auction.getName());

        verify(bidRepository).existsByListingId(7L);
        verify(listingRepository).saveAndFlush(auction);
    }

    @Test
    void replaceListingRejectsChangingAuctionTypeAfterBids() {
        Listing auction = listing(
                7L,
                "Auction listing",
                product(3L, "Novel"),
                user(4L, "seller")
        );

        auction.setSaleType(SaleTypeEnum.AUCTION);

        when(listingRepository.findById(7L))
                .thenReturn(Optional.of(auction));

        when(bidRepository.existsByListingId(7L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> listingService.replaceListing(
                        7L,
                        request(
                                SaleTypeEnum.FIXED,
                                null,
                                "Fixed-price listing",
                                null
                        ),
                        4L
                )
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(SaleTypeEnum.AUCTION, auction.getSaleType());

        verify(listingRepository, never()).saveAndFlush(any(Listing.class));
    }

    @Test
    void deleteListingRejectsAuctionWithBids() {
        Listing auction = listing(
                7L,
                "Auction listing",
                product(3L, "Novel"),
                user(4L, "seller")
        );

        auction.setSaleType(SaleTypeEnum.AUCTION);
        auction.setActive(true);

        when(listingRepository.findById(7L))
                .thenReturn(Optional.of(auction));

        when(bidRepository.existsByListingId(7L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> listingService.deleteListing(7L, 4L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(auction.isActive());

        verify(bidRepository).existsByListingId(7L);
        verify(listingRepository, never()).deleteById(7L);
        verify(listingRepository, never()).saveAndFlush(any(Listing.class));
    }

    @Test
    void deleteListingAllowsAuctionWithoutBids() {
        Listing auction = listing(
                7L,
                "Auction listing",
                product(3L, "Novel"),
                user(4L, "seller")
        );

        auction.setSaleType(SaleTypeEnum.AUCTION);
        auction.setActive(true);

        when(listingRepository.findById(7L))
                .thenReturn(Optional.of(auction));

        when(bidRepository.existsByListingId(7L))
                .thenReturn(false);

        listingService.deleteListing(7L, 4L);

        assertTrue(auction.isActive());

        verify(bidRepository).existsByListingId(7L);
        verify(listingRepository).deleteById(7L);
        verify(listingRepository, never()).saveAndFlush(any(Listing.class));
    }

    @Test
    void replaceListingAllowsFixedPriceListing() {
        Listing fixed = listing(
                7L,
                "Fixed listing",
                product(3L, "Novel"),
                user(4L, "seller")
        );

        fixed.setSaleType(SaleTypeEnum.FIXED);

        when(listingRepository.findById(7L))
                .thenReturn(Optional.of(fixed));

        when(productRepository.findById(3L))
                .thenReturn(Optional.of(product(3L, "Novel")));

        when(listingRepository.saveAndFlush(fixed))
                .thenReturn(fixed);

        listingService.replaceListing(
                7L,
                request(
                        SaleTypeEnum.FIXED,
                        null,
                        "Updated fixed listing",
                        null
                ),
                4L
        );

        assertEquals("Updated fixed listing", fixed.getName());

        verify(bidRepository, never()).existsByListingId(7L);
        verify(listingRepository).saveAndFlush(fixed);
    }

    @Test
    void deleteListingAllowsFixedPriceListing() {
        Listing fixed = listing(
                7L,
                "Fixed listing",
                product(3L, "Novel"),
                user(4L, "seller")
        );

        fixed.setSaleType(SaleTypeEnum.FIXED);
        fixed.setActive(true);

        when(listingRepository.findById(7L))
                .thenReturn(Optional.of(fixed));

        listingService.deleteListing(7L, 4L);

        assertTrue(fixed.isActive());

        verify(bidRepository, never()).existsByListingId(7L);
        verify(listingRepository).deleteById(7L);
        verify(listingRepository, never()).saveAndFlush(any(Listing.class));
    }
}
