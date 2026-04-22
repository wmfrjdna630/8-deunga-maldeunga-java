package com.team8.backend.global.sse;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
@RequiredArgsConstructor
public class AuctionSsePublisher {

    private final AuctionSseEmitterRegistry registry;

    public void publish(Long auctionId, Object data) {

        SseEmitter emitter = registry.get(auctionId);

        if (emitter == null) return;

        try {
            emitter.send(SseEmitter.event()
                    .name("auction")
                    .data(data));

        } catch (Exception e) {
            registry.remove(auctionId);
        }
    }
}