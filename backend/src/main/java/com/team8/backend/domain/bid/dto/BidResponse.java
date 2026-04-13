package com.team8.backend.domain.bid.dto;

import com.team8.backend.domain.user.entity.User;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BidResponse {
    private Long auctionId;
    private Long currentPrice;
    private Long bidderId;
}