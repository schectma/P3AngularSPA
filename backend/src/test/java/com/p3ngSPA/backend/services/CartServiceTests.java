package com.p3ngSPA.backend.services;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.CartItemRepository;
import com.p3ngSPA.backend.repository.CartRepository;
import com.p3ngSPA.backend.repository.ListingRepository;

@ExtendWith(MockitoExtension.class)
class CartServiceTests {
    @Mock CartRepository cartRepository;
    @Mock CartItemRepository cartItemRepository;
    @Mock ListingRepository listingRepository;
    @InjectMocks CartService service;

    private final Cart cart = new Cart();

    @BeforeEach
    void setUp() {
        cart.setId(1L);
        when(cartRepository.findForCheckout(4L)).thenReturn(Optional.of(cart));
    }

    private Listing listing(Long sellerId) {
        User seller = new User();
        seller.setId(sellerId);
        Listing listing = new Listing();
        listing.setId(7L);
        listing.setSeller(seller);
        listing.setName("Game Boy");
        listing.setPrice(40.0);
        listing.setStockQuantity(3);
        listing.setSaleType(SaleTypeEnum.FIXED);
        listing.setActive(true);
        return listing;
    }

    private CartItem item(Listing listing, int quantity) {
        CartItem item = new CartItem();
        item.setId(9L);
        item.setCart(cart);
        item.setListing(listing);
        item.setQuantity(quantity);
        return item;
    }

    private void assertStatus(HttpStatus expected, Runnable action) {
        var error = assertThrows(ResponseStatusException.class, action::run);
        assertEquals(expected, error.getStatusCode());
        verify(cartItemRepository, never()).save(any());
    }

    private void assertCannotAdd(Listing listing, int quantity) {
        when(listingRepository.findById(7L)).thenReturn(Optional.of(listing));
        assertStatus(HttpStatus.CONFLICT, () -> service.addItem(4L, 7L, quantity));
    }

    @Test
    void getCartCreatesItIfMissingAndReturnsItems() {
        when(cartItemRepository.findByCartIdOrderById(1L))
                .thenReturn(List.of(item(listing(2L), 2)));

        var result = service.getCart(4L);

        verify(cartRepository).createIfMissing(4L);
        assertEquals(1L, result.cartId());
        assertEquals("Game Boy", result.items().get(0).title());
        assertEquals(3, result.items().get(0).stock());
    }

    @Test
    void addItemSavesANewItem() {
        when(listingRepository.findById(7L)).thenReturn(Optional.of(listing(2L)));

        service.addItem(4L, 7L, 2);

        verify(cartItemRepository).save(argThat(i -> i.getQuantity() == 2 && i.getCart() == cart));
    }

    @Test
    void addingAgainIncreasesTheQuantity() {
        Listing listing = listing(2L);
        CartItem existing = item(listing, 1);
        when(listingRepository.findById(7L)).thenReturn(Optional.of(listing));
        when(cartItemRepository.findByCartIdAndListingId(1L, 7L)).thenReturn(Optional.of(existing));

        service.addItem(4L, 7L, 2);

        assertEquals(3, existing.getQuantity());
    }

    @Test
    void cannotAddMoreThanTheStock() {
        assertCannotAdd(listing(2L), 4);
    }

    @Test
    void cannotAddAnAuction() {
        Listing listing = listing(2L);
        listing.setSaleType(SaleTypeEnum.AUCTION);
        assertCannotAdd(listing, 1);
    }

    @Test
    void cannotAddAnInactiveListing() {
        Listing listing = listing(2L);
        listing.setActive(false);
        assertCannotAdd(listing, 1);
    }

    @Test
    void cannotAddYourOwnListing() {
        assertCannotAdd(listing(4L), 1);
    }

    @Test
    void updateQuantityChangesTheItem() {
        CartItem existing = item(listing(2L), 1);
        when(cartItemRepository.findByIdAndCartId(9L, 1L)).thenReturn(Optional.of(existing));

        service.updateQuantity(4L, 9L, 3);

        assertEquals(3, existing.getQuantity());
    }

    @Test
    void cannotRemoveAnItemThatIsNotInYourCart() {
        assertStatus(HttpStatus.NOT_FOUND, () -> service.removeItem(4L, 99L));
        verify(cartItemRepository, never()).delete(any(CartItem.class));
    }
}