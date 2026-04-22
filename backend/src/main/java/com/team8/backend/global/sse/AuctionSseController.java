package com.team8.backend.global.sse;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

@RestController
@RequestMapping("/api/sse/auction")
@RequiredArgsConstructor
public class AuctionSseController {

    private final AuctionSseEmitterRegistry registry;

    @GetMapping("/{auctionId}")
    public SseEmitter connect(@PathVariable Long auctionId) {

        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);

        registry.save(auctionId, emitter);

        emitter.onCompletion(() -> registry.remove(auctionId));
        emitter.onTimeout(() -> registry.remove(auctionId));

        try {
            emitter.send(SseEmitter.event()
                    .name("connect")
                    .data("connected"));
        } catch (IOException e) {
            registry.remove(auctionId);
        }

        return emitter;
    }
}