package com.p3ngSPA.backend.services;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.dto.CartResponse;
import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.repository.CartItemRepository;
import com.p3ngSPA.backend.repository.CartRepository;
import com.p3ngSPA.backend.repository.ListingRepository;

import lombok.RequiredArgsConstructor;

/**
 * Every method locks the user's cart row, so cart changes and checkout
 * for one user happen one at a time.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CartService {
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ListingRepository listingRepository;

    public CartResponse getCart(Long userId) {
        return toResponse(lockedCart(userId));
    }

    public CartResponse addItem(Long userId, Long listingId, int quantity) {
        Cart cart = lockedCart(userId);
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Listing not found"));
        checkPurchasable(listing, userId);

        CartItem item = cartItemRepository.findByCartIdAndListingId(cart.getId(), listingId)
                .orElseGet(() -> {
                    CartItem created = new CartItem();
                    created.setCart(cart);
                    created.setListing(listing);
                    created.setQuantity(0);
                    return created;
                });

        // long, so a huge quantity can't overflow past the stock check
        long total = (long) item.getQuantity() + quantity;
        checkStock(listing, total);
        item.setQuantity((int) total);
        cartItemRepository.save(item);

        return toResponse(cart);
    }

    public CartResponse updateQuantity(Long userId, Long itemId, int quantity) {
        Cart cart = lockedCart(userId);
        CartItem item = ownItem(cart, itemId);
        checkPurchasable(item.getListing(), userId);
        checkStock(item.getListing(), quantity);
        item.setQuantity(quantity); // saved when the transaction commits

        return toResponse(cart);
    }

    public void removeItem(Long userId, Long itemId) {
        cartItemRepository.delete(ownItem(lockedCart(userId), itemId));
    }

    private Cart lockedCart(Long userId) {
        cartRepository.createIfMissing(userId);
        return cartRepository.findForCheckout(userId)
                .orElseThrow(() -> new IllegalStateException("Cart was not created"));
    }

    /** Another user's item looks the same as a missing one. */
    private CartItem ownItem(Cart cart, Long itemId) {
        return cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Cart item not found"));
    }

    private void checkPurchasable(Listing listing, Long userId) {
        if (!listing.isActive()) {
            throw error(HttpStatus.CONFLICT, "This listing is no longer available");
        }
        if (listing.getSaleType() == SaleTypeEnum.AUCTION) {
            throw error(HttpStatus.CONFLICT, "Auction listings cannot be added to the cart");
        }
        if (listing.getSeller().getId().equals(userId)) {
            throw error(HttpStatus.CONFLICT, "You cannot buy your own listing");
        }
    }

    private void checkStock(Listing listing, long quantity) {
        if (quantity > listing.getStockQuantity()) {
            throw error(HttpStatus.CONFLICT, "Only " + listing.getStockQuantity() + " in stock");
        }
    }

    private CartResponse toResponse(Cart cart) {
        return new CartResponse(cart.getId(),
                cartItemRepository.findByCartIdOrderById(cart.getId()).stream()
                        .map(item -> {
                            Listing listing = item.getListing();
                            return new CartResponse.Item(item.getId(), listing.getId(),
                                    listing.getName(), BigDecimal.valueOf(listing.getPrice()),
                                    item.getQuantity(), listing.getStockQuantity(),
                                    listing.getImageUrl());
                        })
                        .toList());
    }

    private static ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}