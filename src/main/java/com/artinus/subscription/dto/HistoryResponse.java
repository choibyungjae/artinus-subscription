package com.artinus.subscription.dto;

import com.artinus.subscription.domain.SubscriptionHistory;
import com.artinus.subscription.domain.SubscriptionStatus;

import java.time.LocalDateTime;
import java.util.List;

public record HistoryResponse(
    List<HistoryItem> history,
    String summary
) {
    public record HistoryItem(
        String channelName,
        SubscriptionStatus statusBefore,
        SubscriptionStatus statusAfter,
        LocalDateTime createdAt
    ) {
        public static HistoryItem from(SubscriptionHistory h) {
            return new HistoryItem(
                h.getChannel().getName(),
                h.getStatusBefore(),
                h.getStatusAfter(),
                h.getCreatedAt()
            );
        }
    }
}
