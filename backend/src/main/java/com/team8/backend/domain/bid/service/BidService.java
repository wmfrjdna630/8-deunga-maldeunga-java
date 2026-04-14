package com.team8.backend.domain.bid.service;

import com.team8.backend.domain.auction.entity.Auction;
import com.team8.backend.domain.auction.repository.AuctionRepository;
import com.team8.backend.domain.bid.dto.BidRequest;
import com.team8.backend.domain.bid.dto.BidResponse;
import com.team8.backend.domain.bid.repository.BidRepository;
import com.team8.backend.domain.user.entity.User;
import com.team8.backend.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BidService {

    private final BidRepository bidRepository;
    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;

    @Transactional
    public BidResponse createBid(BidRequest request){
        try {
            Auction auction=auctionRepository.findById(request.getAuctionId())
                    .orElseThrow(()->new RuntimeException("경매 없음"));

            User bidder = userRepository.findById(request.getBidderId())
                    .orElseThrow(() -> new RuntimeException("사용자 없음"));
            //1. 검증
            validateBid(auction,request);

            //2. 상태변경
            auction.placeBid(bidder, request.getBidPrice());
        }
    }
    private void validateBid (Auction auction, BidRequest request,){
        // 1. 경매 종료 여부
        if(LocalDateTime.now().isAfter(auction.getEndedAt())){}

        // 2. 현재가보다 높은지
        if(request.getBidPrice()<=auction.getCurrentPrice()){}

    }
}
