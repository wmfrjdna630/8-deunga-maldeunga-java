package com.team8.backend.domain.bid.service;

import com.team8.backend.domain.auction.entity.Auction;
import com.team8.backend.domain.auction.repository.AuctionRepository;
import com.team8.backend.domain.bid.dto.BidRequest;
import com.team8.backend.domain.bid.dto.BidResponse;
import com.team8.backend.domain.bid.entity.Bid;
import com.team8.backend.domain.bid.repository.BidRepository;
import com.team8.backend.domain.user.entity.User;
import com.team8.backend.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BidService {

    private final BidRepository bidRepository;
    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;

    @Transactional
    public BidResponse createBid(BidRequest request) {
        Auction auction = auctionRepository.findById(request.getAuctionId())
                .orElseThrow(() -> new RuntimeException("경매 없음"));

        User bidder = userRepository.findById(request.getBidderId())
                .orElseThrow(() -> new RuntimeException("사용자 없음"));

        //1. 검증
        validateBid(auction, request);

        //2. 경매 상태변경
        auction.placeBid(bidder, request.getBidPrice());
        try {

            //3.5분 자동연장 로직
            extendAuctionIfNeeded(auction);

            //4. 입찰 로그 저장
            Bid bid = new Bid(bidder, auction, request.getBidPrice(), LocalDateTime.now());

            bidRepository.save(bid);

        } catch (Exception e) {
            throw new RuntimeException("BidService: 간이에러");
        }

        return new BidResponse(
                auction.getAuctionId(),
                auction.getCurrentPrice(),
                auction.getLastBidder().getUserId()
        );
    }

    private void extendAuctionIfNeeded(Auction auction) {

        LocalDateTime now = LocalDateTime.now();

        if (auction.getEndedAt().minusMinutes(5).isBefore(now)) {
            auction.extendEndTime(5);
        }
    }

    private void validateBid(Auction auction, BidRequest request) {
        // 1. 경매 종료 여부
        if (LocalDateTime.now().isAfter(auction.getEndedAt())) {
            throw new RuntimeException("경매 종료됨");
        }

        // 2. 현재가보다 높은지
        if (request.getBidPrice() <= auction.getCurrentPrice()) {
            throw new RuntimeException("현재가 보다 높아야 함");
        }

        // 3. 최소 입찰 단위 충족
        if ((request.getBidPrice() - auction.getCurrentPrice()) < auction.getBidUnit()) {
            throw new RuntimeException("최소 입찰 단위 미충족");

        }
    }
}