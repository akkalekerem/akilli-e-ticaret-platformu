package com.eticaret.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AiAssistantTest {

    ObjectMapper mapper = new ObjectMapper();

    @Test
    void withoutKeyNoCallIsMadeAndModeIsRules() {
        LlmClient noKey = LlmClientFactory.create(new AiProperties("gemini", 5, null, null));
        AiAssistant ai = new AiAssistant(noKey, mapper);

        assertThat(ai.isAvailable()).isFalse();
        assertThat(ai.askJson("s", "u", Map.of())).isEmpty();
        assertThat(ai.status().mode()).isEqualTo("RULES");
        assertThat(ai.status().provider()).isEqualTo("gemini");
    }

    @Test
    void factoryPicksTheProviderThatHasAKey() {
        AiProperties onlyClaude = new AiProperties("gemini", 5, null, new AiProperties.Claude("sk-test", null));
        assertThat(LlmClientFactory.create(onlyClaude).provider()).isEqualTo("claude");
        assertThat(LlmClientFactory.create(onlyClaude).model()).isEqualTo("claude-opus-5-5");
    }

    @Test
    void parsesJsonEvenWhenWrappedInCodeFences() {
        AiAssistant ai = new AiAssistant(FakeLlmClient.answering("```json\n{\"a\":1}\n```"), mapper);
        assertThat(ai.askJson("s", "u", Map.of()).orElseThrow().path("a").asInt()).isEqualTo(1);
    }

    @Test
    void failurePausesAiForAMinuteThenRetries() {
        MutableClock clock = new MutableClock();
        FakeLlmClient failing = FakeLlmClient.failing();
        AiAssistant ai = new AiAssistant(failing, mapper, clock);

        assertThat(ai.askJson("s", "u", Map.of())).isEmpty();
        assertThat(ai.status().mode()).isEqualTo("PAUSED");
        assertThat(ai.status().lastError()).contains("bağlantı yok");

        ai.askJson("s", "u", Map.of());            // bekleme süresinde çağrı yapılmaz
        assertThat(failing.userPrompts).hasSize(1);

        clock.now = clock.now.plus(AiAssistant.COOLDOWN).plusSeconds(1);
        ai.askJson("s", "u", Map.of());
        assertThat(failing.userPrompts).hasSize(2);
    }

    @Test
    void claudeSchemaGetsAdditionalPropertiesFalseOnEveryObject() {
        Map<String, Object> strict = ClaudeClient.strict(Map.of("type", "object", "properties",
                Map.of("items", Map.of("type", "array", "items", Map.of("type", "object")))));
        assertThat(strict.get("additionalProperties")).isEqualTo(false);
        @SuppressWarnings("unchecked")
        Map<String, Object> inner = (Map<String, Object>) ((Map<String, Object>) ((Map<String, Object>)
                strict.get("properties")).get("items")).get("items");
        assertThat(inner.get("additionalProperties")).isEqualTo(false);
    }

    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");

        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
