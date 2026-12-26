package com.p3ngSPA.backend.controllers;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.p3ngSPA.backend.dto.ListingSummary;
import com.p3ngSPA.backend.dto.ListingRequest;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.services.ListingService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;



@RestController
@RequestMapping("/listings")
@RequiredArgsConstructor
public class ListingController {
    private final ListingService listingService;

    //example pageable query parameter /listings?page=0&size=20&sort=id,asc
    @GetMapping
    public ResponseEntity<Page<ListingSummary>> getListings(
        @RequestParam(required = false) Long productId,
        @RequestParam(required = false) Long sellerId,
        @RequestParam(required = false) Double minPrice,
        @RequestParam(required = false) Double maxPrice,
        @RequestParam(required = false) String query,
        @RequestParam(required = false) SaleTypeEnum saleType,
        @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(
                listingService.findListings(productId, sellerId, minPrice, maxPrice, query, saleType, pageable));
    }

    //throws 400 bad request if NewListingRequest validation fails
    @PostMapping
    public ResponseEntity<ListingSummary> createListing(@Valid @RequestBody ListingRequest req, @RequestParam Long sellerId){
        ListingSummary saved = listingService.createNewListing(req, sellerId);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Listing> getListingById(@PathVariable Long id){
        return ResponseEntity.ok(listingService.findListById(id));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<ListingSummary> replaceListingById(@PathVariable Long id, @Valid @RequestBody ListingRequest req) {
        return ResponseEntity.ok(listingService.replaceListing(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteListing(@PathVariable Long id){
        listingService.deleteListing(id);
        return ResponseEntity.noContent().build(); 
    }
}
