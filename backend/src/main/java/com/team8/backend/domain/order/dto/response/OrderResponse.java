package com.team8.backend.domain.order.dto.response;

import com.team8.backend.domain.order.entity.OrderStatus;

import java.time.LocalDateTime;

public record OrderResponse(
        Long orderId,
        Long auctionId,
        String auctionTitle,
        String auctionImageUrl,
        Long bidderId,
        Long sellerId,
        Long finalPrice,
        OrderStatus status,
        String shippingAddress,
        String trackingNumber,
        LocalDateTime createdAt,
        LocalDateTime paidAt,
        LocalDateTime paymentDeadline,
        LocalDateTime deliveryDeadline,
        Long version
) {
}