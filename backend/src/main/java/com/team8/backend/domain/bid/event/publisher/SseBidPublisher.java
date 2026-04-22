package com.team8.backend.domain.bid.event.publisher;

import com.team8.backend.domain.bid.event.BidEvent;
import com.team8.backend.global.sse.AuctionSsePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SseBidPublisher implements BidPushPublisher {

    private final AuctionSsePublisher ssePublisher;

    @Override
    public void publish(BidEvent event) {
        ssePublisher.publish(event.getAuctionId(), event);
    }
}

