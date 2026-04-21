package com.team8.backend.domain.bid.dto;

import com.team8.backend.domain.auction.entity.AuctionStatus;

import java.time.LocalDateTime;

public record MyBidResponse(
        Long bidId,
        Long auctionId,
        String auctionTitle,
        String auctionImageUrl,
        Long myBidPrice,
        Long currentPrice,
        AuctionStatus auctionStatus,
        Long sellerId,
        String sellerNickname,
        LocalDateTime bidAt,
        LocalDateTime auctionEndedAt,
        Long lastBidderId
) {
}
