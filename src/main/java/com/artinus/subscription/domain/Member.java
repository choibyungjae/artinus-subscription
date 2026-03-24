package com.artinus.subscription.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionStatus status = SubscriptionStatus.NONE;

    public Member(String phone, SubscriptionStatus status) {
        this.phone = phone;
        this.status = status;
    }

    public void updateStatus(SubscriptionStatus newStatus) {
        this.status = newStatus;
    }
}
