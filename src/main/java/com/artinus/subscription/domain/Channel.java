package com.artinus.subscription.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
public class Channel {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChannelType type;

    public boolean canSubscribe() {
        return type == ChannelType.BOTH || type == ChannelType.SUBSCRIBE_ONLY;
    }

    public boolean canUnsubscribe() {
        return type == ChannelType.BOTH || type == ChannelType.UNSUBSCRIBE_ONLY;
    }
}
