package com.eticaret.ai;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * FACTORY deseni - "ai.provider" ayarına göre doğru adaptörü üretir.
 * Gemini birincil sağlayıcıdır; AI_PROVIDER=claude yapılınca Claude kullanılır.
 * Seçilen sağlayıcının anahtarı yoksa ama diğerinin varsa, anahtarı olan seçilir.
 */
@Configuration
public class LlmClientFactory {

    @Bean
    public LlmClient llmClient(AiProperties props) {
        return create(props);
    }

    public static LlmClient create(AiProperties props) {
        Duration timeout = Duration.ofSeconds(props.timeoutSeconds());
        LlmClient gemini = new GeminiClient(props.gemini(), timeout);
        LlmClient claude = new ClaudeClient(props.claude(), timeout);
        LlmClient preferred = "claude".equals(props.provider()) ? claude : gemini;
        LlmClient other = preferred == gemini ? claude : gemini;
        return !preferred.isConfigured() && other.isConfigured() ? other : preferred;
    }
}
