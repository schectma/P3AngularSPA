package com.p3ngSPA.backend.controllers;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.p3ngSPA.backend.dto.OrderDetail;
import com.p3ngSPA.backend.dto.OrderSummary;
import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.OrderService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    // role=buyer: orders I placed. role=seller: orders with my listings. role=all: both.
    @GetMapping
    public ResponseEntity<Map<String, List<OrderSummary>>> getAllOrders(
            @AuthenticationPrincipal UserDetailsAdapter user,
            @RequestParam(defaultValue = "buyer") String role) {
        return ResponseEntity.ok(Map.of("orders", orderService.findOrders(user.getId(), role)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderDetail> getOrderById(
            @AuthenticationPrincipal UserDetailsAdapter user, @PathVariable Long id) {
        return ResponseEntity.ok(orderService.findOrder(id, user.getId()));
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<OrderSummary> payOrder(
            @AuthenticationPrincipal UserDetailsAdapter user, @PathVariable Long id) {
        return ResponseEntity.ok(orderService.pay(id, user.getId()));
    }

    @PostMapping("/checkout")
    public ResponseEntity<OrderSummary> checkout(@AuthenticationPrincipal UserDetailsAdapter user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.checkout(user.getId()));
    }
}
