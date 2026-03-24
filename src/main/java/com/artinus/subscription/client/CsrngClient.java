package com.artinus.subscription.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Recover;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
public class CsrngClient {

    private static final String URL = "https://csrng.net/csrng/csrng.php?min=0&max=1";

    private final RestTemplate restTemplate = new RestTemplate();

    @Retryable(
        retryFor = Exception.class,
        maxAttempts = 3,
        backoff = @Backoff(delay = 500, multiplier = 2)
    )
    public int getRandom() {
        log.info("Calling csrng API");
        CsrngResponse[] responses = restTemplate.getForObject(URL, CsrngResponse[].class);
        if (responses == null || responses.length == 0 || !"success".equals(responses[0].status())) {
            throw new RuntimeException("csrng API 응답 오류");
        }
        return responses[0].random();
    }

    @Recover
    public int recover(Exception e) {
        log.error("csrng API 호출 실패 (3회 재시도 후): {}", e.getMessage());
        throw new RuntimeException("외부 API(csrng) 일시적 장애. 잠시 후 다시 시도해주세요.");
    }

    public record CsrngResponse(String status, int min, int max, int random) {}
}
