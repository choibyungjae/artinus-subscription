package com.artinus.subscription.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
public class SubscriptionHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    private Channel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionStatus statusBefore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionStatus statusAfter;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public SubscriptionHistory(Member member, Channel channel,
                                SubscriptionStatus statusBefore, SubscriptionStatus statusAfter) {
        this.member = member;
        this.channel = channel;
        this.statusBefore = statusBefore;
        this.statusAfter = statusAfter;
        this.createdAt = LocalDateTime.now();
    }
}
