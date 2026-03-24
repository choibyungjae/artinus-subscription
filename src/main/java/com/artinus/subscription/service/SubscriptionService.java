package com.artinus.subscription.service;

import com.artinus.subscription.client.CsrngClient;
import com.artinus.subscription.client.LlmClient;
import com.artinus.subscription.domain.*;
import com.artinus.subscription.dto.HistoryResponse;
import com.artinus.subscription.dto.SubscriptionRequest.*;
import com.artinus.subscription.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubscriptionService {

    private final MemberRepository memberRepository;
    private final ChannelRepository channelRepository;
    private final SubscriptionHistoryRepository historyRepository;
    private final CsrngClient csrngClient;
    private final LlmClient llmClient;

    @Transactional
    public void subscribe(SubscribeRequest req) {
        Channel channel = getChannel(req.channelId());
        if (!channel.canSubscribe()) {
            throw new IllegalArgumentException("해당 채널은 구독이 불가능합니다.");
        }

        Member member = memberRepository.findByPhone(req.phone())
            .orElse(null);

        SubscriptionStatus currentStatus = (member == null) ? null : member.getStatus();
        validateSubscribeTransition(currentStatus, req.targetStatus());

        // 외부 API 호출
        int random = csrngClient.getRandom();
        if (random == 0) {
            throw new RuntimeException("외부 API 응답에 의해 트랜잭션이 롤백됩니다.");
        }

        if (member == null) {
            member = memberRepository.save(new Member(req.phone(), req.targetStatus()));
            historyRepository.save(new SubscriptionHistory(member, channel, SubscriptionStatus.NONE, req.targetStatus()));
        } else {
            SubscriptionStatus before = member.getStatus();
            member.updateStatus(req.targetStatus());
            historyRepository.save(new SubscriptionHistory(member, channel, before, req.targetStatus()));
        }
    }

    @Transactional
    public void unsubscribe(UnsubscribeRequest req) {
        Channel channel = getChannel(req.channelId());
        if (!channel.canUnsubscribe()) {
            throw new IllegalArgumentException("해당 채널은 해지가 불가능합니다.");
        }

        Member member = memberRepository.findByPhone(req.phone())
            .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 회원입니다."));

        validateUnsubscribeTransition(member.getStatus(), req.targetStatus());

        int random = csrngClient.getRandom();
        if (random == 0) {
            throw new RuntimeException("외부 API 응답에 의해 트랜잭션이 롤백됩니다.");
        }

        SubscriptionStatus before = member.getStatus();
        member.updateStatus(req.targetStatus());
        historyRepository.save(new SubscriptionHistory(member, channel, before, req.targetStatus()));
    }

    @Transactional(readOnly = true)
    public HistoryResponse getHistory(String phone) {
        Member member = memberRepository.findByPhone(phone)
            .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 회원입니다."));

        List<HistoryResponse.HistoryItem> items = historyRepository
            .findByMemberOrderByCreatedAtAsc(member)
            .stream()
            .map(HistoryResponse.HistoryItem::from)
            .toList();

        String summary = llmClient.summarize(phone, items);
        return new HistoryResponse(items, summary);
    }

    // 구독 전이 검증
    private void validateSubscribeTransition(SubscriptionStatus current, SubscriptionStatus target) {
        if (target == SubscriptionStatus.NONE) {
            throw new IllegalArgumentException("구독하기의 목표 상태는 '구독 안함'이 될 수 없습니다.");
        }
        if (current == null) return; // 신규 회원은 어떤 상태든 가능

        switch (current) {
            case NONE -> {} // NORMAL, PREMIUM 모두 가능
            case NORMAL -> {
                if (target != SubscriptionStatus.PREMIUM)
                    throw new IllegalArgumentException("일반 구독에서는 프리미엄 구독으로만 변경 가능합니다.");
            }
            case PREMIUM -> throw new IllegalArgumentException("프리미엄 구독은 더 이상 구독 업그레이드가 불가능합니다.");
        }
    }

    // 해지 전이 검증
    private void validateUnsubscribeTransition(SubscriptionStatus current, SubscriptionStatus target) {
        switch (current) {
            case PREMIUM -> {
                if (target == SubscriptionStatus.PREMIUM)
                    throw new IllegalArgumentException("현재 상태와 동일한 상태로 변경할 수 없습니다.");
            }
            case NORMAL -> {
                if (target != SubscriptionStatus.NONE)
                    throw new IllegalArgumentException("일반 구독에서는 '구독 안함'으로만 해지 가능합니다.");
            }
            case NONE -> throw new IllegalArgumentException("이미 구독하지 않은 상태입니다.");
        }
    }

    private Channel getChannel(Long channelId) {
        return channelRepository.findById(channelId)
            .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 채널입니다."));
    }
}
