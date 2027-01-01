package com.p3ngSPA.backend.repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.data.jpa.domain.Specification;

import com.p3ngSPA.backend.models.ConditionEnum;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.SaleTypeEnum;

public final class ListingSpecs {

    private ListingSpecs() {}

    public static Specification<Listing> isActive() {
        return (root, query, cb) -> cb.and(
                cb.isTrue(root.get("active")),
                cb.or(
                        cb.notEqual(root.get("saleType"), SaleTypeEnum.AUCTION),
                        cb.greaterThan(root.get("auctionEndsAt"), OffsetDateTime.now(ZoneOffset.UTC))));
    }

    public static Specification<Listing> isInactive() {
        return (root, query, cb) -> cb.or(
                cb.isFalse(root.get("active")),
                cb.and(
                        cb.equal(root.get("saleType"), SaleTypeEnum.AUCTION),
                        cb.lessThanOrEqualTo(root.get("auctionEndsAt"), OffsetDateTime.now(ZoneOffset.UTC))));
    }

    public static Specification<Listing> all() {
        return (root, query, cb) -> cb.conjunction();
    }


    public static Specification<Listing> hasSaleType(SaleTypeEnum saleType) {
        return (root, query, cb) ->
                saleType == null ? null : cb.equal(root.get("saleType"), saleType);
    }

    public static Specification<Listing> hasCondition(ConditionEnum condition) {
        return (root, query, cb) ->
                condition == null ? null : cb.equal(root.get("condition"), condition);
    }

    public static Specification<Listing> hasProductId(Long productId) {
        return (root, query, cb) ->
                productId == null ? null : cb.equal(root.get("product").get("id"), productId);
    }

    public static Specification<Listing> hasCategoryId(Long categoryId) {
        return (root, query, cb) -> categoryId == null
                ? null
                : cb.equal(root.get("product").get("category").get("id"), categoryId);
    }

    public static Specification<Listing> hasSellerId(Long sellerId) {
        return (root, query, cb) ->
                sellerId == null ? null : cb.equal(root.get("seller").get("id"), sellerId);
    }

    public static Specification<Listing> minPrice(Double minPrice) {
        return (root, query, cb) ->
                minPrice == null ? null : cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<Listing> maxPrice(Double maxPrice) {
        return (root, query, cb) ->
                maxPrice == null ? null : cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }

    public static Specification<Listing> nameContains(String rawQuery) {
        return (root, query, cb) -> {
            if (rawQuery == null || rawQuery.isBlank()) {
                return null;
            }
            String escaped = escapeLike(rawQuery.trim().toLowerCase());
            return cb.like(cb.lower(root.get("name")), "%" + escaped + "%", '\\');
        };
    }

    private static String escapeLike(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}