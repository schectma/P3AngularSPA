package com.p3ngSPA.backend.services;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.dto.OrderDetail;
import com.p3ngSPA.backend.dto.OrderSummary;
import com.p3ngSPA.backend.dto.OrderSummary.OrderStatus;
import com.p3ngSPA.backend.models.Cart;
import com.p3ngSPA.backend.models.CartItem;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.Order;
import com.p3ngSPA.backend.models.OrderItem;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.CartItemRepository;
import com.p3ngSPA.backend.repository.CartRepository;
import com.p3ngSPA.backend.repository.ListingRepository;
import com.p3ngSPA.backend.repository.OrderItemRepository;
import com.p3ngSPA.backend.repository.OrderRepository;
import com.p3ngSPA.backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;

    @Transactional
    public OrderSummary checkout(Long userId) {
        // Locking the cart stops a double click from ordering it twice.
        Cart cart = cartRepository.findForCheckout(userId)
                .filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "Your cart is empty"));

        // A fixed locking order avoids deadlocks between buyers.
        List<CartItem> cartItems = cart.getItems().stream()
                .sorted(Comparator.comparing((CartItem i) -> i.getListing().getId()))
                .toList();

        Order order = new Order();
        order.setBuyer(userRepository.getReferenceById(userId));
        order.setStatus(OrderStatus.PAID.name()); // no real payment is processed

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem cartItem : cartItems) {
            Listing listing = cartItem.getListing();
            int quantity = cartItem.getQuantity();

            if (quantity <= 0) {
                throw error(HttpStatus.BAD_REQUEST, "Invalid quantity");
            }
            if (listing.getSaleType() == SaleTypeEnum.AUCTION) {
                throw error(HttpStatus.CONFLICT, listing.getName() + " is an auction");
            }
            if (listing.getSeller().getId().equals(userId)) {
                throw error(HttpStatus.CONFLICT, "You cannot buy your own listing");
            }
            if (listingRepository.decrementStock(listing.getId(), quantity) == 0) {
                throw error(HttpStatus.CONFLICT, "Not enough stock for " + listing.getName());
            }

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setListing(listing);
            item.setQuantity(quantity);
            item.setUnitPrice(BigDecimal.valueOf(listing.getPrice()));
            orderItems.add(item);
            total = total.add(item.getUnitPrice().multiply(BigDecimal.valueOf(quantity)));
        }

        order.setTotal(total);
        orderRepository.save(order);
        orderItemRepository.saveAll(orderItems);
        order.getItems().addAll(orderItems);

        cartItemRepository.deleteAll(cartItems);
        cart.getItems().clear();

        return toSummary(order, userId);
    }

    @Transactional(readOnly = true)
    public List<OrderSummary> findOrders(Long userId, String role) {
        List<Order> orders = switch (role) {
            case "buyer" -> orderRepository.findByBuyerIdOrderByCreatedAtDesc(userId);
            case "seller" -> orderRepository.findSoldBy(userId);
            case "all" -> orderRepository.findAllInvolving(userId);
            default -> throw error(HttpStatus.BAD_REQUEST, "role must be buyer, seller or all");
        };
        return orders.stream().map(order -> toSummary(order, userId)).toList();
    }

    @Transactional(readOnly = true)
    public OrderDetail findOrder(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(this::notFound);

        boolean isBuyer = order.getBuyer().getId().equals(userId);

        List<OrderItem> visible = isBuyer
                ? order.getItems()
                : itemsSoldBy(order, userId);

        if (!isBuyer && visible.isEmpty()) {
            throw notFound();
        }

        return new OrderDetail(
                order.getId(),
                order.getBuyer().getId(),
                sellerIdsOf(visible),
                OrderStatus.valueOf(order.getStatus()),
                isBuyer ? order.getTotal() : totalOf(visible),
                order.getCreatedAt(),
                toItems(visible));
    }

    /** Stock was already reserved when the pending order was made. */
    @Transactional
    public OrderSummary pay(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
                .filter(o -> o.getBuyer().getId().equals(userId))
                .orElseThrow(this::notFound);

        if (!OrderStatus.PENDING_PAYMENT.name().equals(order.getStatus())) {
            throw error(HttpStatus.CONFLICT, "This order is not awaiting payment");
        }
        order.setStatus(OrderStatus.PAID.name());
        return toSummary(order, userId);
    }

    private List<OrderItem> itemsSoldBy(Order order, Long sellerId) {
        return order.getItems().stream()
                .filter(i -> i.getListing().getSeller().getId().equals(sellerId))
                .toList();
    }

    private BigDecimal totalOf(List<OrderItem> items) {
        return items.stream()
                .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** A seller sees only their own items, total and ID. */
    private OrderSummary toSummary(Order order, Long viewerId) {
        boolean isBuyer = order.getBuyer().getId().equals(viewerId);

        List<OrderItem> visible = isBuyer
                ? order.getItems()
                : itemsSoldBy(order, viewerId);

        return new OrderSummary(
                order.getId(),
                order.getBuyer().getId(),
                sellerIdsOf(visible),
                OrderStatus.valueOf(order.getStatus()),
                isBuyer ? order.getTotal() : totalOf(visible),
                order.getCreatedAt(),
                toItems(visible));
    }

    private List<Long> sellerIdsOf(List<OrderItem> items) {
    List<Long> sellerIds = new ArrayList<>();

        for (OrderItem item : items) {
            Listing listing = item.getListing();
            User seller = listing.getSeller();
            Long sellerId = seller.getId();

            sellerIds.add(sellerId);
        }

        return sellerIds.stream()
                .distinct()
                .toList();
    }

    private ResponseStatusException notFound() {
        return error(HttpStatus.NOT_FOUND, "Order not found");
    }

    private static ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }

    private OrderDetail.Item toItem(OrderItem item) {
        Listing listing = item.getListing();

        return new OrderDetail.Item(
                listing.getId(),
                listing.getSeller().getId(),
                listing.getName(),
                item.getQuantity(),
                item.getUnitPrice());
    }

    private List<OrderDetail.Item> toItems(List<OrderItem> items) {
        return items.stream()
                .map(this::toItem)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderSummary> findAllOrders() {
        return orderRepository.findAll()
                .stream()
                .map(this::toAdminSummary)
                .toList();
    }

    private OrderSummary toAdminSummary(Order order) {
        List<OrderItem> items = order.getItems();

        return new OrderSummary(
                order.getId(),
                order.getBuyer().getId(),
                sellerIdsOf(items),
                OrderStatus.valueOf(order.getStatus()),
                order.getTotal(),
                order.getCreatedAt(),
                toItems(items)
        );
    }

}
