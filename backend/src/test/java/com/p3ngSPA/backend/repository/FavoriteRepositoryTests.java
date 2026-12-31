package com.p3ngSPA.backend.repository;

import com.p3ngSPA.backend.models.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@TestPropertySource(properties = {
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class FavoriteRepositoryTests {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private FavoriteRepository favoriteRepository;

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
        category.setName("Favorite Test Category");
        entityManager.persist(category);

        Product product = new Product();
        product.setName("Favorite Test Product");
        product.setCategory(category);
        entityManager.persist(product);

        Listing listing = new Listing();
        listing.setProduct(product);
        listing.setSeller(seller);
        listing.setName("Favorite Test Listing");
        listing.setPrice(19.99);
        listing.setStockQuantity(10);
        listing.setCondition(ConditionEnum.USED);
        listing.setSaleType(SaleTypeEnum.FIXED);
        listing.setActive(true);
        entityManager.persist(listing);

        return listing;
    }

    private Favorite createFavorite(User user, Listing listing) {
        Favorite favorite = new Favorite();
        favorite.setUser(user);
        favorite.setListing(listing);
        return favoriteRepository.saveAndFlush(favorite);
    }

    @Test
    void favoritePersistsWithRelationships() {
        User user = createUser("favorite@example.com");
        Listing listing = createListing(user);
        Favorite favorite = createFavorite(user, listing);

        Long favoriteId = favorite.getId();
        Long userId = user.getId();
        Long listingId = listing.getId();

        entityManager.clear();

        Favorite retrieved = favoriteRepository.findById(favoriteId)
                .orElseThrow();

        assertEquals(userId, retrieved.getUser().getId());
        assertEquals(listingId, retrieved.getListing().getId());
        assertFalse(retrieved.isPriceAlert());
        assertNotNull(retrieved.getCreatedAt());
    }

    @Test
    void findByUserIdReturnsOnlyThatUsersFavorites() {
        User firstUser = createUser("first@example.com");
        User secondUser = createUser("second@example.com");
        Listing listing = createListing(firstUser);

        createFavorite(firstUser, listing);
        createFavorite(secondUser, listing);

        entityManager.clear();

        var favorites = favoriteRepository.findByUserId(firstUser.getId());

        assertEquals(1, favorites.size());
        assertEquals(firstUser.getId(), favorites.get(0).getUser().getId());
    }

    @Test
    void findByUserIdAndListingIdReturnsMatchingFavorite() {
        User user = createUser("lookup@example.com");
        Listing listing = createListing(user);
        createFavorite(user, listing);

        entityManager.clear();

        var result = favoriteRepository.findByUserIdAndListingId(
                user.getId(), listing.getId());

        assertTrue(result.isPresent());
        assertEquals(listing.getId(), result.get().getListing().getId());
    }

    @Test
    void existsByUserIdAndListingIdDetectsExistingFavorite() {
        User user = createUser("exists@example.com");
        Listing listing = createListing(user);

        assertFalse(favoriteRepository.existsByUserIdAndListingId(
                user.getId(), listing.getId()));

        createFavorite(user, listing);

        assertTrue(favoriteRepository.existsByUserIdAndListingId(
                user.getId(), listing.getId()));
    }

    @Test
    void userCannotFavoriteSameListingTwice() {
        User user = createUser("duplicate@example.com");
        Listing listing = createListing(user);

        createFavorite(user, listing);

        Favorite duplicate = new Favorite();
        duplicate.setUser(user);
        duplicate.setListing(listing);

        assertThrows(
                RuntimeException.class,
                () -> favoriteRepository.saveAndFlush(duplicate)
        );
    }
}