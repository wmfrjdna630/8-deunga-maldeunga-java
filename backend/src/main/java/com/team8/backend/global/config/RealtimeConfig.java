package com.team8.backend.global.config;

import com.team8.backend.domain.bid.event.publisher.BidPushPublisher;
import com.team8.backend.domain.bid.event.publisher.SseBidPublisher;
import com.team8.backend.domain.bid.event.publisher.WsBidPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RealtimeConfig {

    @Bean
    public BidPushPublisher bidPushPublisher(
            RealtimeProperties properties,
            SseBidPublisher sse,
            WsBidPublisher ws
    ) {
        return properties.getType().equals("SSE") ? sse : ws;
    }
}