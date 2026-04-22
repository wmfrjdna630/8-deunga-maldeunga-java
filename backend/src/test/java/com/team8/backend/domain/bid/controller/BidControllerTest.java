package com.team8.backend.domain.bid.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.team8.backend.domain.bid.dto.BidRequest;
import com.team8.backend.domain.bid.dto.BidResponse;
import com.team8.backend.domain.bid.service.BidService;
import com.team8.backend.global.exception.CustomException;
import com.team8.backend.global.exception.ErrorCode;
import com.team8.backend.global.security.CustomUserDetails;
import com.team8.backend.global.security.JwtProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static com.team8.backend.domain.user.entity.UserRole.ROLE_USER;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// 컨트롤러 테스트 webMvcTest
@WebMvcTest(BidController.class)
class BidControllerTest {

    @Autowired MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());
    //모킹한 객체 의도적으로 주입
    @MockitoBean
    BidService bidService;

    @MockitoBean
    JwtProvider jwtProvider;
    private static final Long USER_ID    = 2L;
    private static final Long AUCTION_ID = 10L;
    private static final String NICKNAME = "사용자22";

    // ═══════════════════════════════════════════════
    // POST /api/auctions/bids
    // ═══════════════════════════════════════════════
    @Nested
    @DisplayName("POST /api/auctions/bids - 입찰 생성")
    class CreateBid {

        @Test
        @DisplayName("정상 입찰 → 200 OK, BidResponse 반환")
        void success() throws Exception {
            BidRequest req = new BidRequest(AUCTION_ID, 2000L);
            BidResponse res = new BidResponse(AUCTION_ID, 2000L, USER_ID, LocalDateTime.now(),NICKNAME);
            given(bidService.createBid(eq(USER_ID), any(BidRequest.class))).willReturn(res);

            mockMvc.perform(post("/api/auctions/bids")
                            .with(csrf())
                            .with(user(mockUserDetails(USER_ID)))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.auctionId").value(AUCTION_ID))
                    .andExpect(jsonPath("$.data.bidPrice").value(2000))
                    .andExpect(jsonPath("$.data.bidderId").value(USER_ID));
        }

        @Test
        @DisplayName("미인증 요청 → 401 Unauthorized")
        void unauthorized() throws Exception {
            mockMvc.perform(post("/api/auctions/bids")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new BidRequest(AUCTION_ID, 2000L))))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("존재하지 않는 경매 → 404 (AUCTION_NOT_FOUND)")
        void auctionNotFound() throws Exception {
            given(bidService.createBid(any(), any()))
                    .willThrow(new CustomException(ErrorCode.AUCTION_NOT_FOUND));

            mockMvc.perform(post("/api/auctions/bids")
                            .with(csrf())
                            .with(user(mockUserDetails(USER_ID)))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new BidRequest(999L, 2000L))))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("현재가 이하 입찰 → 400 (BID_TOO_LOW)")
        void bidTooLow() throws Exception {
            given(bidService.createBid(any(), any()))
                    .willThrow(new CustomException(ErrorCode.BID_TOO_LOW));

            mockMvc.perform(post("/api/auctions/bids")
                            .with(csrf())
                            .with(user(mockUserDetails(USER_ID)))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new BidRequest(AUCTION_ID, 100L))))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("본인 경매 입찰 → 400 (SELF_BIDDING)")
        void selfBidding() throws Exception {
            given(bidService.createBid(any(), any()))
                    .willThrow(new CustomException(ErrorCode.SELF_BIDDING));

            mockMvc.perform(post("/api/auctions/bids")
                            .with(csrf())
                            .with(user(mockUserDetails(USER_ID)))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new BidRequest(AUCTION_ID, 2000L))))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("종료된 경매 입찰 → 400 (INVALID_AUCTION_STATE)")
        void invalidAuctionState() throws Exception {
            given(bidService.createBid(any(), any()))
                    .willThrow(new CustomException(ErrorCode.INVALID_AUCTION_STATE));

            mockMvc.perform(post("/api/auctions/bids")
                            .with(csrf())
                            .with(user(mockUserDetails(USER_ID)))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new BidRequest(AUCTION_ID, 2000L))))
                    .andExpect(status().isBadRequest());
        }
    }

    // ═══════════════════════════════════════════════
    // GET /api/auctions/{auctionId}/bids
    // ═══════════════════════════════════════════════
    @Nested
    @DisplayName("GET /api/auctions/{auctionId}/bids - 입찰 목록 조회")
    class GetAuctionBids {

        @Test
        @DisplayName("정상 조회 → 200 OK, 배열 반환")
        void success() throws Exception {
            List<BidResponse> bids = List.of(
                    new BidResponse(AUCTION_ID, 2000L, 2L, LocalDateTime.now(),NICKNAME),
                    new BidResponse(AUCTION_ID, 1500L, 3L, LocalDateTime.now().minusMinutes(3),NICKNAME)
            );
            given(bidService.getAuctionBids(AUCTION_ID)).willReturn(bids);

            mockMvc.perform(get("/api/auctions/{auctionId}/bids", AUCTION_ID)
                            .with(user(mockUserDetails(USER_ID))))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(2))
                    .andExpect(jsonPath("$.data[0].bidPrice").value(2000))
                    .andExpect(jsonPath("$.data[1].bidPrice").value(1500));
        }

        @Test
        @DisplayName("입찰 없는 경매 → 200 OK, 빈 배열")
        void emptyBids() throws Exception {
            given(bidService.getAuctionBids(AUCTION_ID)).willReturn(List.of());

            mockMvc.perform(get("/api/auctions/{auctionId}/bids", AUCTION_ID)
                            .with(user(mockUserDetails(USER_ID))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(0));
        }

        @Test
        @DisplayName("미인증 요청도 목록 조회 가능 (공개 API인 경우)")
        void publicAccess() throws Exception {
            given(bidService.getAuctionBids(AUCTION_ID)).willReturn(List.of());

            mockMvc.perform(get("/api/auctions/{auctionId}/bids", AUCTION_ID))
                    .andExpect(status().isOk());
        }
    }

    // ═══════════════════════════════════════════════
    // 헬퍼
    // ═══════════════════════════════════════════════
    private CustomUserDetails mockUserDetails(Long userId) {
        // CustomUserDetails 생성자 시그니처에 맞게 수정하세요
        return new CustomUserDetails(userId, "user@test.com", ROLE_USER,"nickname");
    }
}
