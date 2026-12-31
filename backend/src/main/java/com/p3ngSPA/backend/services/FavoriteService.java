package com.p3ngSPA.backend.services;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.p3ngSPA.backend.models.Favorite;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.repository.FavoriteRepository;
import com.p3ngSPA.backend.repository.ListingRepository;
import com.p3ngSPA.backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;

    public record FavoriteResponse(Long listingId, String title, Double currentPrice) {}

    @Transactional(readOnly = true)
    public List<FavoriteResponse> getFavorites(Long userId) {
        return favoriteRepository.findByUserId(userId).stream()
                .map(favorite -> {
                    Listing listing = favorite.getListing();
                    return new FavoriteResponse(
                            listing.getId(),
                            listing.getName(),
                            listing.getPrice()
                    );
                })
                .toList();
    }

    @Transactional
    public FavoriteResponse addFavorite(Long userId, Long listingId) {
        Listing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Listing not found"));

        if (favoriteRepository.existsByUserIdAndListingId(userId, listingId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Listing already favorited");
        }

        Favorite favorite = new Favorite();
        favorite.setUser(userRepository.getReferenceById(userId));
        favorite.setListing(listing);

        favoriteRepository.save(favorite);

        return new FavoriteResponse(
                listing.getId(),
                listing.getName(),
                listing.getPrice()
        );
    }

    @Transactional
    public void removeFavorite(Long userId, Long listingId) {
        Favorite favorite = favoriteRepository
                .findByUserIdAndListingId(userId, listingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Favorite not found"));

        favoriteRepository.delete(favorite);
    }
}