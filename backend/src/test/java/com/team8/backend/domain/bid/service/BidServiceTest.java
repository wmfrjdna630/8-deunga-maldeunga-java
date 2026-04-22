package com.team8.backend.domain.bid.service;

import com.team8.backend.domain.auction.entity.Auction;
import com.team8.backend.domain.auction.entity.AuctionStatus;
import com.team8.backend.domain.auction.repository.AuctionRepository;
import com.team8.backend.domain.bid.dto.BidRequest;
import com.team8.backend.domain.bid.dto.BidResponse;
import com.team8.backend.domain.bid.dto.MyBidResponse;
import com.team8.backend.domain.bid.entity.Bid;
import com.team8.backend.domain.bid.event.BidEvent;
import com.team8.backend.domain.bid.repository.BidRepository;
import com.team8.backend.domain.user.entity.User;
import com.team8.backend.domain.user.repository.UserRepository;
import com.team8.backend.global.exception.CustomException;
import com.team8.backend.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BidServiceTest {

    @InjectMocks
    private BidService bidService;

    @Mock private BidRepository bidRepository;
    @Mock private AuctionRepository auctionRepository;
    @Mock private UserRepository userRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    // ── 공통 픽스처 ──────────────────────────────────
    private User seller;
    private User bidder;
    private Auction auction;

    @BeforeEach
    void setUp() {
        seller = mockUser(1L, "seller");
        bidder = mockUser(2L, "bidder");
        // 현재가 1000, 입찰단위 500, 30분 뒤 종료
        auction = mockAuction(10L, seller, 1000L, 500L, LocalDateTime.now().plusMinutes(30));
    }

    // ═══════════════════════════════════════════════
    // createBid
    // ═══════════════════════════════════════════════
    @Nested
    @DisplayName("createBid")
    class CreateBid {

        @Test
        @DisplayName("정상 입찰 → BidResponse 반환 + Bid 저장 + 이벤트 발행")
        void success() {
            // given
            BidRequest req = new BidRequest(10L, 2000L); // 현재가 1000, 단위 500 → 유효
            given(auctionRepository.findById(10L)).willReturn(Optional.of(auction));
            given(userRepository.getReferenceById(2L)).willReturn(bidder);
            given(bidRepository.save(any(Bid.class))).willAnswer(inv -> inv.getArgument(0));

            // when
            BidResponse result = bidService.createBid(2L, req);

            // then
            assertThat(result).isNotNull();
            verify(bidRepository).save(any(Bid.class));

            ArgumentCaptor<BidEvent> captor = ArgumentCaptor.forClass(BidEvent.class);
            verify(eventPublisher).publishEvent(captor.capture());
            BidEvent event = captor.getValue();
            assertThat(event.getAuctionId()).isEqualTo(10L);
            assertThat(event.getBidPrice()).isEqualTo(2000L);
            assertThat(event.getBidderId()).isEqualTo(2L);
        }

        @Test
        @DisplayName("존재하지 않는 경매 → AUCTION_NOT_FOUND")
        void auctionNotFound() {
            given(auctionRepository.findById(999L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> bidService.createBid(2L, new BidRequest(999L, 2000L)))
                    .isInstanceOf(CustomException.class)
                    .extracting(e -> ((CustomException) e).getErrorCode())
                    .isEqualTo(ErrorCode.AUCTION_NOT_FOUND);

            verify(bidRepository, never()).save(any());
            verify(eventPublisher, never()).publishEvent(any());
        }

        @Test
        @DisplayName("판매자가 본인 경매에 입찰 → SELF_BIDDING")
        void selfBidding() {
            given(auctionRepository.findById(10L)).willReturn(Optional.of(auction));
            given(userRepository.getReferenceById(1L)).willReturn(seller); // seller == auction.getSeller()

            assertThatThrownBy(() -> bidService.createBid(1L, new BidRequest(10L, 2000L)))
                    .isInstanceOf(CustomException.class)
                    .extracting(e -> ((CustomException) e).getErrorCode())
                    .isEqualTo(ErrorCode.SELF_BIDDING);
        }

        @Test
        @DisplayName("현재가 이하 입찰가 → BID_TOO_LOW")
        void bidTooLow_equal() {
            given(auctionRepository.findById(10L)).willReturn(Optional.of(auction));
            given(userRepository.getReferenceById(2L)).willReturn(bidder);

            // 현재가와 동일한 금액 (strictly greater 조건)
            assertThatThrownBy(() -> bidService.createBid(2L, new BidRequest(10L, 1000L)))
                    .isInstanceOf(CustomException.class)
                    .extracting(e -> ((CustomException) e).getErrorCode())
                    .isEqualTo(ErrorCode.BID_TOO_LOW);
        }

        @Test
        @DisplayName("현재가보다 낮은 입찰가 → BID_TOO_LOW")
        void bidTooLow_lower() {
            given(auctionRepository.findById(10L)).willReturn(Optional.of(auction));
            given(userRepository.getReferenceById(2L)).willReturn(bidder);

            assertThatThrownBy(() -> bidService.createBid(2L, new BidRequest(10L, 500L)))
                    .isInstanceOf(CustomException.class)
                    .extracting(e -> ((CustomException) e).getErrorCode())
                    .isEqualTo(ErrorCode.BID_TOO_LOW);
        }

        @Test
        @DisplayName("최소 입찰 단위 미달 → INVALID_BID_UNIT")
        void invalidBidUnit() {
            given(auctionRepository.findById(10L)).willReturn(Optional.of(auction));
            given(userRepository.getReferenceById(2L)).willReturn(bidder);

            // 현재가 1000, 단위 500 → 차이 200은 단위 미달
            assertThatThrownBy(() -> bidService.createBid(2L, new BidRequest(10L, 1200L)))
                    .isInstanceOf(CustomException.class)
                    .extracting(e -> ((CustomException) e).getErrorCode())
                    .isEqualTo(ErrorCode.INVALID_BID_UNIT);
        }

        @Test
        @DisplayName("종료된 경매 입찰 → INVALID_AUCTION_STATE")
        void auctionAlreadyEnded() {
            Auction endedAuction = mockAuction(11L, seller, 1000L, 500L,
                    LocalDateTime.now().minusMinutes(1));
            given(auctionRepository.findById(11L)).willReturn(Optional.of(endedAuction));
            given(userRepository.getReferenceById(2L)).willReturn(bidder);

            assertThatThrownBy(() -> bidService.createBid(2L, new BidRequest(11L, 2000L)))
                    .isInstanceOf(CustomException.class)
                    .extracting(e -> ((CustomException) e).getErrorCode())
                    .isEqualTo(ErrorCode.INVALID_AUCTION_STATE);
        }

        @Test
        @DisplayName("종료 5분 이내 입찰 → extendEndTime(5) 호출됨")
        void autoExtend_whenBidNearEnd() {
            // 3분 뒤 종료 예정 → 5분 미만 남음
            Auction nearEndAuction = mockAuction(12L, seller, 1000L, 500L,
                    LocalDateTime.now().plusMinutes(3));
            given(auctionRepository.findById(12L)).willReturn(Optional.of(nearEndAuction));
            given(userRepository.getReferenceById(2L)).willReturn(bidder);
            given(bidRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

            bidService.createBid(2L, new BidRequest(12L, 2000L));

            // extendEndTime(5)이 정확히 1번 호출되었는지 검증
            verify(nearEndAuction).extendEndTime(5);
        }

        @Test
        @DisplayName("종료 5분 초과 남은 경매 입찰 → extendEndTime 호출 안 됨")
        void noExtend_whenEnoughTimeLeft() {
            // 충분한 시간 남음 (10분)
            Auction stableAuction = mockAuction(13L, seller, 1000L, 500L,
                    LocalDateTime.now().plusMinutes(10));
            given(auctionRepository.findById(13L)).willReturn(Optional.of(stableAuction));
            given(userRepository.getReferenceById(2L)).willReturn(bidder);
            given(bidRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

            bidService.createBid(2L, new BidRequest(13L, 2000L));

            // extendEndTime이 한 번도 호출되지 않아야 함
            verify(stableAuction, never()).extendEndTime(anyInt());
        }
    }

    // ═══════════════════════════════════════════════
    // getAuctionBids
    // ═══════════════════════════════════════════════
    @Nested
    @DisplayName("getAuctionBids")
    class GetAuctionBids {

        @Test
        @DisplayName("입찰 목록 반환 - 최신순 2건")
        void success() {
            LocalDateTime now = LocalDateTime.now();
            Bid bid1 = new Bid(bidder, auction, 2000L, now);
            Bid bid2 = new Bid(bidder, auction, 1500L, now.minusMinutes(5));
            given(bidRepository.findByAuction_AuctionIdOrderByBidedAtDesc(10L))
                    .willReturn(List.of(bid1, bid2));

            List<BidResponse> result = bidService.getAuctionBids(10L);

            assertThat(result).hasSize(2);
            assertThat(result.get(0).bidPrice()).isEqualTo(2000L);
            assertThat(result.get(1).bidPrice()).isEqualTo(1500L);
        }

        @Test
        @DisplayName("입찰 없으면 빈 리스트 반환")
        void empty() {
            given(bidRepository.findByAuction_AuctionIdOrderByBidedAtDesc(10L))
                    .willReturn(List.of());

            assertThat(bidService.getAuctionBids(10L)).isEmpty();
        }

        @Test
        @DisplayName("BidResponse 필드 매핑 검증")
        void fieldMapping() {
            LocalDateTime bidTime = LocalDateTime.of(2024, 6, 1, 12, 0);
            Bid bid = new Bid(bidder, auction, 3000L, bidTime);
            given(bidRepository.findByAuction_AuctionIdOrderByBidedAtDesc(10L))
                    .willReturn(List.of(bid));

            BidResponse response = bidService.getAuctionBids(10L).get(0);

            assertThat(response.auctionId()).isEqualTo(10L);
            assertThat(response.bidPrice()).isEqualTo(3000L);
            assertThat(response.bidderId()).isEqualTo(2L);
            assertThat(response.bidedAt()).isEqualTo(bidTime);
        }
    }

    // ═══════════════════════════════════════════════
    // getMyBids
    // ═══════════════════════════════════════════════
    @Nested
    @DisplayName("getMyBids")
    class GetMyBids {

        @Test
        @DisplayName("내 최신 입찰 목록 반환")
        void success() {
            Bid bid = new Bid(bidder, auction, 2000L, LocalDateTime.now());
            given(bidRepository.findLatestByBidderUserId(2L)).willReturn(List.of(bid));

            List<MyBidResponse> result = bidService.getMyBids(2L);

            assertThat(result).hasSize(1);
            assertThat(result.get(0).myBidPrice()).isEqualTo(2000L);
            assertThat(result.get(0).auctionId()).isEqualTo(10L);
        }

        @Test
        @DisplayName("입찰 이력 없으면 빈 리스트")
        void empty() {
            given(bidRepository.findLatestByBidderUserId(2L)).willReturn(List.of());

            assertThat(bidService.getMyBids(2L)).isEmpty();
        }

        @Test
        @DisplayName("내가 최고 입찰자인 경우 isWinning=true")
        void isWinning_true() {
            // lastBidder = bidder(userId=2)
            given(auction.getLastBidder()).willReturn(bidder);
            Bid bid = new Bid(bidder, auction, 2000L, LocalDateTime.now());
            given(bidRepository.findLatestByBidderUserId(2L)).willReturn(List.of(bid));

            MyBidResponse resp = bidService.getMyBids(2L).get(0);

            assertThat(resp.isWinning()).isTrue();
        }

        @Test
        @DisplayName("내가 최고 입찰자가 아닌 경우 isWinning=false")
        void isWinning_false() {
            User otherBidder = mockUser(3L, "other");
            given(auction.getLastBidder()).willReturn(otherBidder);
            Bid bid = new Bid(bidder, auction, 1500L, LocalDateTime.now());
            given(bidRepository.findLatestByBidderUserId(2L)).willReturn(List.of(bid));

            MyBidResponse resp = bidService.getMyBids(2L).get(0);

            assertThat(resp.isWinning()).isFalse();
        }
    }

    // ═══════════════════════════════════════════════
    // getMyBidHistory
    // ═══════════════════════════════════════════════
    @Nested
    @DisplayName("getMyBidHistory")
    class GetMyBidHistory {

        @Test
        @DisplayName("특정 경매의 내 입찰 이력 반환 - 최신순")
        void success() {
            LocalDateTime now = LocalDateTime.now();
            Bid bid1 = new Bid(bidder, auction, 2000L, now);
            Bid bid2 = new Bid(bidder, auction, 1500L, now.minusMinutes(3));
            given(bidRepository.findAllByBidderUserIdAndAuctionIdOrderByBidedAtDesc(2L, 10L))
                    .willReturn(List.of(bid1, bid2));

            List<MyBidResponse> result = bidService.getMyBidHistory(2L, 10L);

            assertThat(result).hasSize(2);
            assertThat(result.get(0).myBidPrice()).isEqualTo(2000L);
            assertThat(result.get(1).myBidPrice()).isEqualTo(1500L);
        }

        @Test
        @DisplayName("해당 경매 입찰 이력 없으면 빈 리스트")
        void empty() {
            given(bidRepository.findAllByBidderUserIdAndAuctionIdOrderByBidedAtDesc(2L, 10L))
                    .willReturn(List.of());

            assertThat(bidService.getMyBidHistory(2L, 10L)).isEmpty();
        }
    }

    // ═══════════════════════════════════════════════
    // 헬퍼 (Mock 객체 생성)
    // ═══════════════════════════════════════════════

    /**
     * User mock: userId, nickname만 stubbing
     */
    private User mockUser(Long userId, String nickname) {
        User user = mock(User.class);
        given(user.getUserId()).willReturn(userId);
        given(user.getNickname()).willReturn(nickname);
        given(user.getCreatedAt()).willReturn(LocalDateTime.now());
        return user;
    }

    /**
     * Auction mock: 테스트에 필요한 필드만 stubbing.
     * placeBid / extendEndTime 의 실제 동작을 반영하려면
     * 실제 Auction 인스턴스를 사용하거나 해당 메서드를 추가로 stub 하세요.
     */
    private Auction mockAuction(Long auctionId, User seller,
                                Long currentPrice, Long bidUnit,
                                LocalDateTime endedAt) {
        Auction auction = mock(Auction.class);
        given(auction.getAuctionId()).willReturn(auctionId);
        given(auction.getSeller()).willReturn(seller);
        given(auction.getCurrentPrice()).willReturn(currentPrice);
        given(auction.getBidUnit()).willReturn(Math.toIntExact(bidUnit));
        // mutable endedAt 시뮬레이션
        final LocalDateTime[] endedAtHolder = {endedAt};
        given(auction.getEndedAt()).willAnswer(inv -> endedAtHolder[0]);
        doAnswer(inv -> {
            int minutes = inv.getArgument(0);
            endedAtHolder[0] = endedAtHolder[0].plusMinutes(minutes);
            return null;
        }).when(auction).extendEndTime(anyInt());
        given(auction.getLastBidder()).willReturn(bidder); // 기본값; 필요 시 테스트에서 재정의
        given(auction.getStatus()).willReturn(AuctionStatus.ONGOING);
        return auction;
    }
}
