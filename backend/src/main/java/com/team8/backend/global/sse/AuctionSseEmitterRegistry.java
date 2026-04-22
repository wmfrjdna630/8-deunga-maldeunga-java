package com.team8.backend.global.sse;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AuctionSseEmitterRegistry {

    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    public void save(Long auctionId, SseEmitter emitter) {
        emitters.put(auctionId, emitter);
    }

    public SseEmitter get(Long auctionId) {
        return emitters.get(auctionId);
    }

    public void remove(Long auctionId) {
        emitters.remove(auctionId);
    }
}