package com.p3ngSPA.backend.controllers;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.FavoriteService;
import com.p3ngSPA.backend.services.FavoriteService.FavoriteResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    public record FavoriteRequest(
            @NotNull @Positive Long listingId
    ) {}

    @GetMapping
    public Map<String, List<FavoriteResponse>> getFavorites(
            @AuthenticationPrincipal UserDetailsAdapter user) {

        return Map.of("favorites", favoriteService.getFavorites(user.getId()));
    }

    @PostMapping
    public ResponseEntity<FavoriteResponse> addFavorite(
            @AuthenticationPrincipal UserDetailsAdapter user,
            @Valid @RequestBody FavoriteRequest request) {

        FavoriteResponse favorite = favoriteService.addFavorite(
                user.getId(), request.listingId());

        return ResponseEntity.status(HttpStatus.CREATED).body(favorite);
    }

    @DeleteMapping("/{listingId}")
    public ResponseEntity<Void> removeFavorite(
            @AuthenticationPrincipal UserDetailsAdapter user,
            @PathVariable Long listingId) {

        favoriteService.removeFavorite(user.getId(), listingId);

        return ResponseEntity.noContent().build();
    }
}