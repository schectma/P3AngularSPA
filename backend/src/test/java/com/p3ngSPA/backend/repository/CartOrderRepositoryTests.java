package com.p3ngSPA.backend.repository;

import com.p3ngSPA.backend.models.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@TestPropertySource(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CartOrderRepositoryTests {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    private User createUser(String email) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("test-hash");
        user.setDisplayName("Test User");

        entityManager.persist(user);
        return user;
    }

    private Listing createListing(User seller) {
        Category category = new Category();
        category.setName("Test Category");
        entityManager.persist(category);

        Product product = new Product();
        product.setName("Test Product");
        product.setCategory(category);
        entityManager.persist(product);

        Listing listing = new Listing();
        listing.setProduct(product);
        listing.setSeller(seller);
        listing.setName("Test Listing");
        listing.setPrice(19.99);
        listing.setStockQuantity(10);
        listing.setCondition(ConditionEnum.USED);
        listing.setSaleType(SaleTypeEnum.FIXED);
        listing.setActive(true);

        entityManager.persist(listing);
        return listing;
    }

    private Cart createCart(User user) {
        Cart cart = new Cart();
        cart.setUser(user);
        return cartRepository.saveAndFlush(cart);
    }

    private Order createOrder(User buyer) {
        Order order = new Order();
        order.setBuyer(buyer);
        order.setTotal(new BigDecimal("19.99"));
        order.setStatus("PENDING");
        return orderRepository.saveAndFlush(order);
    }

    @Test
    void cartPersistsWithUser() {
        User user = createUser("cart@example.com");
        Cart cart = createCart(user);

        Long cartId = cart.getId();
        Long userId = user.getId();

        entityManager.clear();

        Cart retrieved = cartRepository.findById(cartId)
                .orElseThrow();

        assertEquals(cartId, retrieved.getId());
        assertEquals(userId, retrieved.getUser().getId());
    }

    @Test
    void userCannotHaveMultipleCarts() {
        User user = createUser("unique@example.com");

        createCart(user);

        Cart duplicate = new Cart();
        duplicate.setUser(user);

        assertThrows(
                RuntimeException.class,
                () -> cartRepository.saveAndFlush(duplicate)
        );
    }

    @Test
    void cartItemPersistsWithRelationships() {
        User user = createUser("cartitem@example.com");
        Cart cart = createCart(user);
        Listing listing = createListing(user);

        CartItem item = new CartItem();
        item.setCart(cart);
        item.setListing(listing);
        item.setQuantity(3);

        CartItem saved = cartItemRepository.saveAndFlush(item);

        Long itemId = saved.getId();
        Long cartId = cart.getId();
        Long listingId = listing.getId();

        entityManager.clear();

        CartItem retrieved = cartItemRepository.findById(itemId)
                .orElseThrow();

        assertEquals(cartId, retrieved.getCart().getId());
        assertEquals(listingId, retrieved.getListing().getId());
        assertEquals(3, retrieved.getQuantity());
    }

    @Test
    void orderPersistsWithBuyerAndTimestamp() {
        User buyer = createUser("order@example.com");
        Order order = createOrder(buyer);

        Long orderId = order.getId();
        Long buyerId = buyer.getId();

        entityManager.clear();

        Order retrieved = orderRepository.findById(orderId)
                .orElseThrow();

        assertEquals(buyerId, retrieved.getBuyer().getId());
        assertEquals("PENDING", retrieved.getStatus());
        assertNotNull(retrieved.getCreatedAt());
    }

    @Test
    void orderItemPersistsWithRelationships() {
        User buyer = createUser("orderitem@example.com");
        Listing listing = createListing(buyer);
        Order order = createOrder(buyer);

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setListing(listing);
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("19.99"));

        OrderItem saved = orderItemRepository.saveAndFlush(item);

        Long itemId = saved.getId();
        Long orderId = order.getId();
        Long listingId = listing.getId();

        entityManager.clear();

        OrderItem retrieved = orderItemRepository.findById(itemId)
                .orElseThrow();

        assertEquals(orderId, retrieved.getOrder().getId());
        assertEquals(listingId, retrieved.getListing().getId());
    }

    @Test
    void orderItemPreservesPriceAndQuantity() {
        User buyer = createUser("price@example.com");
        Listing listing = createListing(buyer);
        Order order = createOrder(buyer);

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setListing(listing);
        item.setQuantity(4);
        item.setUnitPrice(new BigDecimal("19.99"));

        OrderItem saved = orderItemRepository.saveAndFlush(item);

        Long itemId = saved.getId();

        entityManager.clear();

        OrderItem retrieved = orderItemRepository.findById(itemId)
                .orElseThrow();

        assertEquals(4, retrieved.getQuantity());

        assertEquals(
                0,
                new BigDecimal("19.99")
                        .compareTo(retrieved.getUnitPrice())
        );
    }
}