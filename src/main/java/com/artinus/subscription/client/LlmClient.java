package com.artinus.subscription.client;

import com.artinus.subscription.dto.HistoryResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class LlmClient {

    @Value("${llm.api-key}")
    private String apiKey;

    @Value("${llm.api-url}")
    private String apiUrl;

    @Value("${llm.model}")
    private String model;

    private final RestTemplate restTemplate = new RestTemplate();

    public String summarize(String phone, List<HistoryResponse.HistoryItem> history) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("LLM API 키 미설정 - 요약 생략");
            return "LLM API 키가 설정되지 않아 요약을 생성할 수 없습니다.";
        }
        if (history.isEmpty()) {
            return "구독 이력이 없습니다.";
        }

        String prompt = buildPrompt(phone, history);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", apiKey);
        headers.set("anthropic-version", "2023-06-01");

        Map<String, Object> body = Map.of(
            "model", model,
            "max_tokens", 512,
            "messages", List.of(Map.of("role", "user", "content", prompt))
        );

        try {
            ResponseEntity<Map> response = restTemplate.exchange(
                apiUrl, HttpMethod.POST, new HttpEntity<>(body, headers), Map.class
            );
            List<Map<String, Object>> content = (List<Map<String, Object>>) response.getBody().get("content");
            return (String) content.get(0).get("text");
        } catch (Exception e) {
            log.error("LLM API 호출 실패: {}", e.getMessage());
            return "요약 생성 중 오류가 발생했습니다.";
        }
    }

    private String buildPrompt(String phone, List<HistoryResponse.HistoryItem> history) {
        StringBuilder sb = new StringBuilder();
        sb.append("아래는 회원(").append(phone).append(")의 구독 이력입니다. 자연어로 간결하게 요약해주세요.\n\n");
        for (HistoryResponse.HistoryItem item : history) {
            sb.append(String.format("- %s | 채널: %s | %s → %s\n",
                item.createdAt().toLocalDate(),
                item.channelName(),
                statusLabel(item.statusBefore()),
                statusLabel(item.statusAfter())
            ));
        }
        return sb.toString();
    }

    private String statusLabel(com.artinus.subscription.domain.SubscriptionStatus status) {
        return switch (status) {
            case NONE -> "구독 안함";
            case NORMAL -> "일반 구독";
            case PREMIUM -> "프리미엄 구독";
        };
    }
}
