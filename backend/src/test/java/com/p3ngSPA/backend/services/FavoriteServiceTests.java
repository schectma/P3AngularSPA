package com.p3ngSPA.backend.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.models.Favorite;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.User;
import com.p3ngSPA.backend.repository.FavoriteRepository;
import com.p3ngSPA.backend.repository.ListingRepository;
import com.p3ngSPA.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTests {

    @Mock FavoriteRepository favoriteRepository;
    @Mock ListingRepository listingRepository;
    @Mock UserRepository userRepository;

    @InjectMocks FavoriteService favoriteService;

    private Listing listing() {
        Listing listing = new Listing();
        listing.setId(12L);
        listing.setName("Game Boy");
        listing.setPrice(49.99);
        return listing;
    }

    @Test
    void getFavoritesReturnsUsersSavedListings() {
        Favorite favorite = new Favorite();
        favorite.setListing(listing());

        when(favoriteRepository.findByUserId(1L))
                .thenReturn(List.of(favorite));

        var results = favoriteService.getFavorites(1L);

        assertEquals(1, results.size());
        assertEquals(12L, results.get(0).listingId());
        assertEquals("Game Boy", results.get(0).title());
    }

    @Test
    void addFavoriteSavesListing() {
        Listing listing = listing();
        User user = new User();
        user.setId(1L);

        when(listingRepository.findById(12L))
                .thenReturn(Optional.of(listing));
        when(userRepository.getReferenceById(1L))
                .thenReturn(user);

        var result = favoriteService.addFavorite(1L, 12L);

        assertEquals(12L, result.listingId());
        verify(favoriteRepository).save(any(Favorite.class));
    }

    @Test
    void addFavoriteRejectsDuplicate() {
        when(listingRepository.findById(12L))
                .thenReturn(Optional.of(listing()));
        when(favoriteRepository.existsByUserIdAndListingId(1L, 12L))
                .thenReturn(true);

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> favoriteService.addFavorite(1L, 12L));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(favoriteRepository, never()).save(any());
    }

    @Test
    void addFavoriteRejectsMissingListing() {
        when(listingRepository.findById(99L))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> favoriteService.addFavorite(1L, 99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void removeFavoriteDeletesOwnedFavorite() {
        Favorite favorite = new Favorite();

        when(favoriteRepository.findByUserIdAndListingId(1L, 12L))
                .thenReturn(Optional.of(favorite));

        favoriteService.removeFavorite(1L, 12L);

        verify(favoriteRepository).delete(favorite);
    }

    @Test
    void removeFavoriteRejectsMissingFavorite() {
        when(favoriteRepository.findByUserIdAndListingId(1L, 12L))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> favoriteService.removeFavorite(1L, 12L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}