package com.p3ngSPA.backend.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.dto.OrderSummary.OrderStatus;
import com.p3ngSPA.backend.models.*;
import com.p3ngSPA.backend.repository.*;
import com.p3ngSPA.backend.dto.OrderSummary;
import com.p3ngSPA.backend.dto.OrderSummary.OrderStatus;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    private static final Long BUYER = 1L;

    @Mock OrderRepository orderRepository;
    @Mock OrderItemRepository orderItemRepository;
    @Mock CartRepository cartRepository;
    @Mock CartItemRepository cartItemRepository;
    @Mock ListingRepository listingRepository;
    @Mock UserRepository userRepository;
    @InjectMocks OrderService service;

    private User user(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }

    private Listing listing(Long id, Long sellerId, double price) {
        Listing listing = new Listing();
        listing.setId(id);
        listing.setSeller(user(sellerId));
        listing.setName("Listing " + id);
        listing.setPrice(price);
        return listing;
    }

    private Cart cartWith(Listing listing, int quantity) {
        CartItem item = new CartItem();
        item.setListing(listing);
        item.setQuantity(quantity);
        Cart cart = new Cart();
        cart.getItems().add(item);
        when(cartRepository.findForCheckout(BUYER)).thenReturn(Optional.of(cart));
        return cart;
    }

    private Order order(String status, Listing... listings) {
        Order order = new Order();
        order.setId(5L);
        order.setBuyer(user(BUYER));
        order.setStatus(status);
        order.setTotal(new BigDecimal("30.00"));
        for (Listing listing : listings) {
            OrderItem item = new OrderItem();
            item.setListing(listing);
            item.setQuantity(1);
            item.setUnitPrice(BigDecimal.valueOf(listing.getPrice()));
            order.getItems().add(item);
        }
        return order;
    }

    private void assertStatus(HttpStatus expected, Runnable action) {
        var error = assertThrows(ResponseStatusException.class, action::run);
        assertEquals(expected, error.getStatusCode());
    }

    private void assertNothingOrdered() {
        verify(orderRepository, never()).save(any());
        verify(cartItemRepository, never()).deleteAll(any());
    }

    @Test
    void checkoutCreatesOrderDecrementsStockAndClearsCart() {
        Cart cart = cartWith(listing(10L, 2L, 12.50), 2);
        List<CartItem> ordered = new ArrayList<>(cart.getItems());
        when(userRepository.getReferenceById(BUYER)).thenReturn(user(BUYER));
        when(listingRepository.decrementStock(10L, 2)).thenReturn(1);

        var result = service.checkout(BUYER);

        assertEquals(OrderStatus.PAID, result.status());
        assertEquals(0, result.total().compareTo(new BigDecimal("25.00")));
        assertEquals(List.of(2L), result.sellerIds());
        verify(cartItemRepository).deleteAll(ordered);
        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void checkoutRejectsEmptyCart() {
        when(cartRepository.findForCheckout(BUYER)).thenReturn(Optional.of(new Cart()));

        assertStatus(HttpStatus.BAD_REQUEST, () -> service.checkout(BUYER));
        assertNothingOrdered();
    }

    @Test
    void checkoutFailsWhenStockIsInsufficient() {
        cartWith(listing(10L, 2L, 12.50), 5);
        when(listingRepository.decrementStock(10L, 5)).thenReturn(0);

        assertStatus(HttpStatus.CONFLICT, () -> service.checkout(BUYER));
        assertNothingOrdered();
    }

    @Test
    void checkoutRejectsOwnListing() {
        cartWith(listing(10L, BUYER, 12.50), 1);

        assertStatus(HttpStatus.CONFLICT, () -> service.checkout(BUYER));
        verify(listingRepository, never()).decrementStock(anyLong(), anyInt());
    }

    @Test
    void checkoutRejectsAuctionListing() {
        Listing auction = listing(10L, 2L, 12.50);
        auction.setSaleType(SaleTypeEnum.AUCTION);
        cartWith(auction, 1);

        assertStatus(HttpStatus.CONFLICT, () -> service.checkout(BUYER));
        assertNothingOrdered();
    }

    @Test
    void sellerSeesOnlyTheirOwnItemsAndTotal() {
        Order order = order("PAID", listing(10L, 2L, 10.0), listing(11L, 3L, 20.0));
        when(orderRepository.findSoldBy(2L)).thenReturn(List.of(order));

        var result = service.findOrders(2L, "seller").get(0);

        assertEquals(List.of(2L), result.sellerIds());
        assertEquals(0, result.total().compareTo(BigDecimal.TEN));
        assertEquals(BUYER, result.buyerId());
    }

    @Test
    void findOrdersRejectsUnknownRole() {
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.findOrders(BUYER, "admin"));
    }

    @Test
    void findOrderIsHiddenFromStrangers() {
        when(orderRepository.findById(5L))
                .thenReturn(Optional.of(order("PAID", listing(10L, 2L, 10.0))));

        assertStatus(HttpStatus.NOT_FOUND, () -> service.findOrder(5L, 99L));
    }

    @Test
    void payMarksPendingOrderAsPaid() {
        Order order = order("PENDING_PAYMENT", listing(10L, 2L, 10.0));
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order));

        assertEquals(OrderStatus.PAID, service.pay(5L, BUYER).status());
        assertEquals("PAID", order.getStatus());
    }

    @Test
    void payRejectsAnOrderThatIsAlreadyPaid() {
        when(orderRepository.findById(5L)).thenReturn(Optional.of(order("PAID")));

        assertStatus(HttpStatus.CONFLICT, () -> service.pay(5L, BUYER));
    }

    @Test
    void findAllOrdersReturnsCompleteOrder() {
        Order order = order(
                "PAID",
                listing(10L, 2L, 10),
                listing(11L, 3L, 20)
        );

        when(orderRepository.findAll()).thenReturn(List.of(order));

        List<OrderSummary> result = service.findAllOrders();

        assertEquals(1, result.size());

        OrderSummary summary = result.get(0);

        assertEquals(5L, summary.orderId());
        assertEquals(1L, summary.buyerId());
        assertEquals(List.of(2L, 3L), summary.sellerIds());
        assertEquals(OrderStatus.PAID, summary.status());
        assertEquals(0, new BigDecimal("30.00").compareTo(summary.total()));

        assertEquals(2, summary.items().size());

        assertEquals(10L, summary.items().get(0).listingId());
        assertEquals(2L, summary.items().get(0).sellerId());

        assertEquals(11L, summary.items().get(1).listingId());
        assertEquals(3L, summary.items().get(1).sellerId());

        verify(orderRepository).findAll();
    }

    @Test
    void findAllOrdersReturnsEmptyList() {
        when(orderRepository.findAll()).thenReturn(List.of());

        List<OrderSummary> result = service.findAllOrders();

        assertTrue(result.isEmpty());

        verify(orderRepository).findAll();
    }

    @Test
    void findAllOrdersReturnsOrdersFromDifferentBuyers() {
        Order first = order("PAID", listing(10L, 2L, 10));
        Order second = order("PENDING_PAYMENT", listing(11L, 3L, 20));

        first.setId(5L);
        second.setId(6L);
        second.setBuyer(user(4L));

        when(orderRepository.findAll()).thenReturn(List.of(first, second));

        List<OrderSummary> result = service.findAllOrders();

        assertEquals(2, result.size());
        assertEquals(List.of(5L, 6L),
                result.stream().map(OrderSummary::orderId).toList());
        assertEquals(List.of(1L, 4L),
                result.stream().map(OrderSummary::buyerId).toList());
    }
}
