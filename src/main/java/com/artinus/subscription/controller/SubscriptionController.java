package com.artinus.subscription.controller;

import com.artinus.subscription.dto.HistoryResponse;
import com.artinus.subscription.dto.SubscriptionRequest.*;
import com.artinus.subscription.service.SubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping("/subscribe")
    public ResponseEntity<Void> subscribe(@Valid @RequestBody SubscribeRequest request) {
        subscriptionService.subscribe(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<Void> unsubscribe(@Valid @RequestBody UnsubscribeRequest request) {
        subscriptionService.unsubscribe(request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/history")
    public ResponseEntity<HistoryResponse> history(@RequestParam String phone) {
        return ResponseEntity.ok(subscriptionService.getHistory(phone));
    }
}
