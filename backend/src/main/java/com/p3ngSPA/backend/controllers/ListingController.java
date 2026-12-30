package com.p3ngSPA.backend.controllers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.UUID;
import java.util.List;
import java.util.Map;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.p3ngSPA.backend.dto.BidRequest;
import com.p3ngSPA.backend.dto.ListingRequest;
import com.p3ngSPA.backend.dto.ListingSummary;
import com.p3ngSPA.backend.dto.StockUpdateRequest;
import com.p3ngSPA.backend.models.ConditionEnum;
import com.p3ngSPA.backend.models.Listing;
import com.p3ngSPA.backend.models.SaleTypeEnum;
import com.p3ngSPA.backend.security.UserDetailsAdapter;
import com.p3ngSPA.backend.services.ListingService;
import com.p3ngSPA.backend.dto.BidResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;



@RestController
@RequestMapping("/listings")
@RequiredArgsConstructor
public class ListingController {
    private final ListingService listingService;

    //example pageable query parameter /listings?page=0&size=20&sort=id,asc
    @GetMapping
    public ResponseEntity<Page<ListingSummary>> getListings(
        @RequestParam(required = false) Long productId,
        @RequestParam(required = false) Long categoryId,
        @RequestParam(required = false) Long sellerId,
        @RequestParam(required = false) Double minPrice,
        @RequestParam(required = false) Double maxPrice,
        @RequestParam(required = false) String query,
        @RequestParam(required = false) SaleTypeEnum saleType,
        @RequestParam(required = false) ConditionEnum condition,
        @RequestParam(required = false) Boolean isActive,
        @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(
                listingService.findListings(
                        isActive, productId, categoryId, sellerId, minPrice, maxPrice, query, saleType, condition, pageable));
    }

    //throws 400 bad request if NewListingRequest validation fails
    @PostMapping
    public ResponseEntity<ListingSummary> createListing(@Valid @RequestBody ListingRequest req, 
                                                        @AuthenticationPrincipal UserDetailsAdapter userDetails){
        ListingSummary saved = listingService.createNewListing(req, userDetails.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Listing> getListingById(@PathVariable Long id){
        return ResponseEntity.ok(listingService.findListById(id));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<ListingSummary> replaceListingById(@PathVariable Long id, 
                                                            @Valid @RequestBody ListingRequest req,
                                                            @AuthenticationPrincipal UserDetailsAdapter userDetails){
        return ResponseEntity.ok(listingService.replaceListing(id, req, userDetails.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteListing(@PathVariable Long id, 
                                            @AuthenticationPrincipal UserDetailsAdapter userDetails){
        listingService.deleteListing(id, userDetails.getId());
        return ResponseEntity.noContent().build(); 
    }

    //uploading image and saving it under uploads/listings folder
    public record ImageUploadResponse(String imageUrl) {}

    @PostMapping("/upload")
    public ResponseEntity<ImageUploadResponse> uploadListingImage(
            @RequestParam("file") MultipartFile file) throws IOException {
        Path uploadDir = Path.of("uploads/listings");
        Files.createDirectories(uploadDir);

        String original = Path.of(Objects.requireNonNullElse(file.getOriginalFilename(), "image"))
                .getFileName()
                .toString();
        String safeName = UUID.randomUUID() + "-" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path target = uploadDir.resolve(safeName);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        String imageUrl = "/uploads/listings/" + safeName;
        return ResponseEntity.ok(new ImageUploadResponse(imageUrl));
    }

    //placing a bid
    @PostMapping("/{id}/bids")
    public ResponseEntity<BidResponse> placeBid(
            @PathVariable Long id,
            @Valid @RequestBody BidRequest req,
            @AuthenticationPrincipal UserDetailsAdapter userDetails){
        
        BidResponse savedBid = listingService.placeBid(
            id,
            userDetails.getId(),
            req.amount()
        );
        
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(savedBid);
    }

    @GetMapping("/{id}/bids")
    public ResponseEntity<Map<String, List<BidResponse>>> getBids(
            @PathVariable Long id) {

        List<BidResponse> bids = listingService.getBids(id);

        return ResponseEntity.ok(Map.of("bids", bids));
    }
}
