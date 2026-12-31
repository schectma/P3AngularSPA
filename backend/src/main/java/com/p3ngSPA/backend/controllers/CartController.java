package com.p3ngSPA.backend.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.p3ngSPA.backend.dto.AddCartItemRequest;
import com.p3ngSPA.backend.dto.CartResponse;
import com.p3ngSPA.backend.dto.UpdateCartItemRequest;
import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.CartService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> getCart(@AuthenticationPrincipal UserDetailsAdapter user) {
        return ResponseEntity.ok(cartService.getCart(user.getId()));
    }

    @PostMapping("/items")
    public ResponseEntity<CartResponse> addItem(
            @AuthenticationPrincipal UserDetailsAdapter user,
            @Valid @RequestBody AddCartItemRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cartService.addItem(user.getId(), req.listingId(), req.quantity()));
    }

    @PatchMapping("/items/{itemId}")
    public ResponseEntity<CartResponse> updateItem(
            @AuthenticationPrincipal UserDetailsAdapter user,
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest req) {
        return ResponseEntity.ok(cartService.updateQuantity(user.getId(), itemId, req.quantity()));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> removeItem(
            @AuthenticationPrincipal UserDetailsAdapter user, @PathVariable Long itemId) {
        cartService.removeItem(user.getId(), itemId);
        return ResponseEntity.noContent().build();
    }
}
