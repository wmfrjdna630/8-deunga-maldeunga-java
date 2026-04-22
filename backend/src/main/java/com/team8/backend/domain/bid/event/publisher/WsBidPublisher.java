package com.team8.backend.domain.bid.event.publisher;

import com.team8.backend.domain.bid.event.BidEvent;
import com.team8.backend.global.websocket.WSEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WsBidPublisher implements BidPushPublisher {

    private final WSEventPublisher wsPublisher;

    @Override
    public void publish(BidEvent event) {
        wsPublisher.publishBid(event.getAuctionId(), event);
    }
}