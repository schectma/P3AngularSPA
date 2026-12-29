package com.p3ngSPA.backend.dto;

import java.time.OffsetDateTime;

import com.p3ngSPA.backend.models.Bid;

public record BidResponse(
        Long bidId,
        Long listingId,
        Long bidderId,
        Double amount,
        OffsetDateTime createdAt
) {

    public static BidResponse from(Bid bid) {
        return new BidResponse(
                bid.getId(),
                bid.getListing().getId(),
                bid.getBidder().getId(),
                bid.getAmount(),
                bid.getCreatedAt()
        );
    }
}