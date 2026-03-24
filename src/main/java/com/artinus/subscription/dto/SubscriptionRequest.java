package com.artinus.subscription.dto;

import com.artinus.subscription.domain.SubscriptionStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class SubscriptionRequest {

    public record SubscribeRequest(
        @NotBlank String phone,
        @NotNull Long channelId,
        @NotNull SubscriptionStatus targetStatus
    ) {}

    public record UnsubscribeRequest(
        @NotBlank String phone,
        @NotNull Long channelId,
        @NotNull SubscriptionStatus targetStatus
    ) {}
}
