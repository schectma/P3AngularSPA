package com.p3ngSPA.backend.services;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.dto.ListingSummary;
import com.p3ngSPA.backend.dto.ListingRequest;
import com.p3ngSPA.backend.exception.IllegalAuctionEndTimeException;
import com.p3ngSPA.backend.exception.IllegalBidPriceException;
import com.p3ngSPA.backend.exception.InvalidAuctionEndTimeException;
import com.p3ngSPA.backend.exception.ListingNotFoundException;
import com.p3ngSPA.backend.exception.NotEnoughStockException;
import com.p3ngSPA.backend.exception.ProductNotFoundException;
import com.p3ngSPA.backend.exception.UserNotFoundException;
import com.p3ngSPA.backend.exception.UserNotMatchSellerException;
import com.p3ngSPA.backend.models.ConditionEnum;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.Product;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.ListingRepository;
import com.p3ngSPA.backend.repository.ListingSpecs;
import com.p3ngSPA.backend.repository.ProductRepository;
import com.p3ngSPA.backend.repository.UserRepository;
import com.p3ngSPA.backend.dto.BidResponse;
import com.p3ngSPA.backend.models.Bid;
import com.p3ngSPA.backend.repository.BidRepository;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ListingService {
    private final ListingRepository listingRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final BidRepository bidRepository;

    public Page<ListingSummary> findListings(
            Boolean isActive,
            Long productId,
            Long categoryId,
            Long sellerId,
            Double minPrice,
            Double maxPrice,
            String query,
            SaleTypeEnum saleType,
            ConditionEnum condition,
            Pageable pageable) {

        Specification<Listing> spec = Specification
                .where(isActive == null ? ListingSpecs.all() : isActive ? ListingSpecs.isActive() : ListingSpecs.isInactive())
                .and(ListingSpecs.hasProductId(productId))
                .and(ListingSpecs.hasCategoryId(categoryId))
                .and(ListingSpecs.hasSellerId(sellerId))
                .and(ListingSpecs.minPrice(minPrice))
                .and(ListingSpecs.maxPrice(maxPrice))
                .and(ListingSpecs.nameContains(query))
                .and(ListingSpecs.hasSaleType(saleType))
                .and(ListingSpecs.hasCondition(condition));

        return listingRepository.findAll(spec, pageable)
                .map(this::toSummaryDto);
    }

    private ListingSummary toSummaryDto(Listing listing) {
        return new ListingSummary(
                listing.getId(),
                listing.getName(),
                listing.getCondition(),
                listing.getPrice(),
                listing.getProduct().getName(),
                listing.getImageUrl(),
                listing.getSaleType(),
                listing.getStockQuantity(),
                listing.isActive()
        );
    }

    public Listing findListById(Long id){
        return listingRepository.findById(id)
                .orElseThrow(() -> new ListingNotFoundException(id));
    }

    @Transactional
    public ListingSummary createNewListing(ListingRequest req, Long currentUserId) {
        if(req.saleType() == SaleTypeEnum.AUCTION){
            //auction sale type but invalid auction end time
            if(req.auctionEndsAt() == null || !req.auctionEndsAt().isAfter(OffsetDateTime.now(ZoneOffset.UTC)))
                throw new InvalidAuctionEndTimeException();
        }
        else if(req.auctionEndsAt() != null)
            //fixed sale type but has an auction end time
            throw new IllegalAuctionEndTimeException();

        Product product = productRepository.findById(req.productId())
                            .orElseThrow(() -> new ProductNotFoundException(req.productId()));
        User seller = userRepository.findById(currentUserId)
                        .orElseThrow(() -> new UserNotFoundException(currentUserId));
        
        Listing listing = new Listing();
        listing.setProduct(product);
        listing.setSeller(seller);
        listing.setName(req.name().trim());
        listing.setDescription(req.description() != null ? req.description().trim() : null);
        listing.setPrice(req.price());
        listing.setStockQuantity(req.stockQuantity());
        listing.setImageUrl(req.imageUrl());
        listing.setCondition(req.condition());
        listing.setSaleType(req.saleType());
        listing.setAuctionEndsAt(req.auctionEndsAt());
        listing.setActive(true);
        
        Listing saved = listingRepository.saveAndFlush(listing);
        return toSummaryDto(saved);
    }

    @Transactional
    public ListingSummary decreaseListingStock(Long id, Integer quantity){
        if (quantity == null || quantity <= 0)
            throw new IllegalArgumentException("Quantity must be positive");

        Listing listing = listingRepository.findById(id)
            .orElseThrow(() -> new ListingNotFoundException(id));
        if(listing.getStockQuantity() < quantity)
            throw new NotEnoughStockException(listing.getStockQuantity());

        Integer stocksLeft = listing.getStockQuantity() - quantity;
        listing.setStockQuantity(stocksLeft);
        
        Listing saved = listingRepository.saveAndFlush(listing);
        return toSummaryDto(saved);
    }

    @Transactional
    public ListingSummary replaceListing(Long id, ListingRequest req, Long userId){
        Listing listing = listingRepository.findById(id)
            .orElseThrow(() -> new ListingNotFoundException(id));
        
        if(listing.getSeller().getId() != userId)
            throw new UserNotMatchSellerException();

        rejectAuctionWithBids(listing);

        if (req.saleType() == SaleTypeEnum.AUCTION) {
            if (req.auctionEndsAt() == null || !req.auctionEndsAt().isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
                throw new InvalidAuctionEndTimeException();
            }
        } else if (req.auctionEndsAt() != null) {
            throw new IllegalAuctionEndTimeException();
        }

        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> new ProductNotFoundException(req.productId()));

        listing.setProduct(product);
        listing.setName(req.name().trim());
        listing.setDescription(req.description() != null ? req.description().trim() : null);
        listing.setPrice(req.price());
        listing.setStockQuantity(req.stockQuantity());
        listing.setImageUrl(req.imageUrl());
        listing.setCondition(req.condition());
        listing.setSaleType(req.saleType());
        listing.setAuctionEndsAt(req.auctionEndsAt());

        Listing saved = listingRepository.saveAndFlush(listing);
        return toSummaryDto(saved);
    }

    @Transactional
    public void deleteListing(Long id, Long userId){
        Listing listing = listingRepository.findById(id)
            .orElseThrow(() -> new ListingNotFoundException(id));
        if(listing.getSeller().getId() != userId)
            throw new UserNotMatchSellerException();
        rejectAuctionWithBids(listing);
        listingRepository.deleteById(id);
    }

    @Transactional
    public BidResponse placeBid(Long listingId, Long currentUserId, Double bidPrice) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ListingNotFoundException(listingId));

        User bidder = userRepository.findById(currentUserId)
                .orElseThrow(() -> new UserNotFoundException(currentUserId));

        Long sellerId = listing.getSeller().getId();
        if (sellerId.equals(currentUserId)) {
            throw new IllegalStateException("Sellers cannot bid on their own listings");
        }

        if (!listing.isActive() || listing.getSaleType() != SaleTypeEnum.AUCTION) {
            throw new IllegalStateException("Listing is not an active auction");
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (listing.getAuctionEndsAt() == null || !listing.getAuctionEndsAt().isAfter(now)) {
            throw new InvalidAuctionEndTimeException();
        }

        Double currentPrice = listing.getPrice();

        if (bidPrice <= currentPrice) {
            throw new IllegalBidPriceException(currentPrice);
        }

        listing.setPrice(bidPrice);
        listingRepository.saveAndFlush(listing);

        Bid bid = new Bid();
        bid.setListing(listing);
        bid.setBidder(bidder);
        bid.setAmount(bidPrice);
        bid.setCreatedAt(now);
        
        Bid savedBid = bidRepository.saveAndFlush(bid);

        return BidResponse.from(savedBid);
    }

    public List<BidResponse> getBids(Long listingId) {

        if (!listingRepository.existsById(listingId)) {
            throw new ListingNotFoundException(listingId);
        }

        return bidRepository
            .findByListingIdOrderByAmountDesc(listingId)
            .stream()
            .map(BidResponse::from)
            .toList();
    }

    private void rejectAuctionWithBids(Listing listing) {
        if (listing.getSaleType() == SaleTypeEnum.AUCTION
                && bidRepository.existsByListingId(listing.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Auction listings cannot be modified after the first bid"
            );
        }
    }
}
