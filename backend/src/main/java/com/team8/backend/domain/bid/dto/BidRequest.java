package com.team8.backend.domain.bid.dto;

import com.team8.backend.domain.auction.entity.Auction;
import com.team8.backend.domain.user.entity.User;
import lombok.Getter;

@Getter
public class BidRequest {
    private Long auctionId;
    private Long bidderId;
    private Long bidPrice;

}