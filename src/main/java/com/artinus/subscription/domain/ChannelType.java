package com.artinus.subscription.domain;

public enum ChannelType {
    BOTH,               // 구독/해지 모두 가능
    SUBSCRIBE_ONLY,     // 구독만 가능
    UNSUBSCRIBE_ONLY    // 해지만 가능
}
