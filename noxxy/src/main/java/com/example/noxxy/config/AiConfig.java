package com.example.noxxy.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * Configuration for AI services using Gemini API.
 */
@Configuration
public class AiConfig {

    @Value("${ai.gemini.api-key:}")
    private String apiKey;

    @Value("${ai.quota.daily-calls:25}")
    private Integer dailyCalls;

    @Value("${ai.quota.daily-tokens:10000}")
    private Integer dailyTokens;

    @Value("${ai.cache.ttl-hours:24}")
    private Integer cacheTtlHours;

    /**
     * Check if AI features are enabled (API key is configured).
     */
    public boolean isAiEnabled() {
        return apiKey != null && !apiKey.isEmpty();
    }

    /**
     * Get daily calls quota.
     */
    public Integer getDailyCallsQuota() {
        return dailyCalls;
    }

    /**
     * Get daily tokens quota.
     */
    public Integer getDailyTokensQuota() {
        return dailyTokens;
    }

    /**
     * Get cache TTL in hours.
     */
    public Integer getCacheTtlHours() {
        return cacheTtlHours;
    }

    /**
     * RestTemplate bean for HTTP calls to Gemini API.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
