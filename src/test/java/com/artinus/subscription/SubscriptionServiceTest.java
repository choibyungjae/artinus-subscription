package com.artinus.subscription;

import com.artinus.subscription.client.CsrngClient;
import com.artinus.subscription.client.LlmClient;
import com.artinus.subscription.domain.*;
import com.artinus.subscription.dto.SubscriptionRequest.*;
import com.artinus.subscription.repository.*;
import com.artinus.subscription.service.SubscriptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock MemberRepository memberRepository;
    @Mock ChannelRepository channelRepository;
    @Mock SubscriptionHistoryRepository historyRepository;
    @Mock CsrngClient csrngClient;
    @Mock LlmClient llmClient;

    @InjectMocks
    SubscriptionService subscriptionService;

    Channel subscribeChannel;
    Channel unsubscribeChannel;

    @BeforeEach
    void setUp() {
        subscribeChannel = mockChannel(ChannelType.SUBSCRIBE_ONLY);
        unsubscribeChannel = mockChannel(ChannelType.UNSUBSCRIBE_ONLY);
    }

    @Test
    @DisplayName("신규 회원 - 일반 구독 성공")
    void newMember_subscribe_success() {
        given(channelRepository.findById(1L)).willReturn(Optional.of(subscribeChannel));
        given(memberRepository.findByPhone("01011112222")).willReturn(Optional.empty());
        given(csrngClient.getRandom()).willReturn(1);
        given(memberRepository.save(any())).willAnswer(inv -> inv.getArgument(0));

        assertThatNoException().isThrownBy(() ->
            subscriptionService.subscribe(new SubscribeRequest("01011112222", 1L, SubscriptionStatus.NORMAL))
        );
    }

    @Test
    @DisplayName("프리미엄 구독 -> 구독 업그레이드 불가")
    void premiumMember_cannotUpgrade() {
        Member premium = new Member("01011112222", SubscriptionStatus.PREMIUM);
        given(channelRepository.findById(1L)).willReturn(Optional.of(subscribeChannel));
        given(memberRepository.findByPhone("01011112222")).willReturn(Optional.of(premium));

        assertThatThrownBy(() ->
            subscriptionService.subscribe(new SubscribeRequest("01011112222", 1L, SubscriptionStatus.PREMIUM))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("해지 전용 채널로 구독 시도 - 실패")
    void unsubscribeChannel_cannotSubscribe() {
        given(channelRepository.findById(5L)).willReturn(Optional.of(unsubscribeChannel));

        assertThatThrownBy(() ->
            subscriptionService.subscribe(new SubscribeRequest("01011112222", 5L, SubscriptionStatus.NORMAL))
        ).isInstanceOf(IllegalArgumentException.class)
         .hasMessageContaining("구독이 불가능");
    }

    @Test
    @DisplayName("외부 API random=0 -> 롤백(예외 발생)")
    void csrng_zero_rollback() {
        given(channelRepository.findById(1L)).willReturn(Optional.of(subscribeChannel));
        given(memberRepository.findByPhone("01011112222")).willReturn(Optional.empty());
        given(csrngClient.getRandom()).willReturn(0);

        assertThatThrownBy(() ->
            subscriptionService.subscribe(new SubscribeRequest("01011112222", 1L, SubscriptionStatus.NORMAL))
        ).isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("구독 안함 상태에서 해지 시도 - 실패")
    void noneStatus_cannotUnsubscribe() {
        Member member = new Member("01011112222", SubscriptionStatus.NONE);
        given(channelRepository.findById(5L)).willReturn(Optional.of(unsubscribeChannel));
        given(memberRepository.findByPhone("01011112222")).willReturn(Optional.of(member));

        assertThatThrownBy(() ->
            subscriptionService.unsubscribe(new UnsubscribeRequest("01011112222", 5L, SubscriptionStatus.NONE))
        ).isInstanceOf(IllegalArgumentException.class);
    }

    private Channel mockChannel(ChannelType type) {
        Channel ch = new Channel();
        try {
            var typeField = Channel.class.getDeclaredField("type");
            typeField.setAccessible(true);
            typeField.set(ch, type);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return ch;
    }
}
