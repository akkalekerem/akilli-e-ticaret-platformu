package com.eticaret.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.models.beta.AnthropicBeta;
import com.anthropic.models.beta.messages.BetaJsonOutputFormat;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaStopReason;
import com.anthropic.models.beta.messages.MessageCreateParams;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Anthropic Claude adaptörü (resmi Anthropic Java SDK'sı ile).
 * - Yanıt, yapılandırılmış çıktı (output_config.format = JSON şeması) ile JSON'a zorlanır.
 * - Basit bir görev olduğu için "effort" düşük tutulur: daha hızlı ve ucuz.
 * - Model güvenlik nedeniyle bir isteği reddederse, sunucu tarafı yedek model
 *   ("fallbacks: default") isteği otomatik olarak yeniden dener.
 */
public class ClaudeClient implements LlmClient {

    private final AiProperties.Claude props;
    private final AnthropicClient client;

    public ClaudeClient(AiProperties.Claude props, Duration timeout) {
        this.props = props;
        this.client = isConfigured()
                ? AnthropicOkHttpClient.builder().apiKey(props.apiKey()).timeout(timeout).build()
                : null;
    }

    @Override
    public String provider() {
        return "claude";
    }

    @Override
    public boolean isConfigured() {
        return props.apiKey() != null && !props.apiKey().isBlank();
    }

    @Override
    public String model() {
        return props.model();
    }

    @Override
    public String generateJson(String systemPrompt, String userPrompt, Map<String, Object> jsonSchema) {
        if (client == null) {
            throw new LlmException("ANTHROPIC_API_KEY tanımlı değil");
        }
        BetaJsonOutputFormat.Schema.Builder schema = BetaJsonOutputFormat.Schema.builder();
        strict(jsonSchema).forEach((k, v) -> schema.putAdditionalProperty(k, JsonValue.from(v)));

        MessageCreateParams params = MessageCreateParams.builder()
                .model(props.model())
                .maxTokens(8000L)
                .system(systemPrompt)
                .addUserMessage(userPrompt)
                .outputConfig(BetaOutputConfig.builder()
                        .effort(BetaOutputConfig.Effort.LOW)
                        .format(BetaJsonOutputFormat.builder().schema(schema.build()).build())
                        .build())
                .fallbacksDefault()
                .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
                .build();
        BetaMessage message;
        try {
            message = client.beta().messages().create(params);
        } catch (AnthropicServiceException e) {
            throw new LlmException("Claude " + e.statusCode() + " döndü: " + e.getMessage());
        } catch (AnthropicException e) {
            throw new LlmException("Claude'a ulaşılamadı: " + e.getMessage(), e);
        }
        BetaStopReason stop = message.stopReason().orElse(null);
        if (BetaStopReason.REFUSAL.equals(stop)) {
            throw new LlmException("Claude isteği yanıtlamadı (refusal)");
        }
        if (BetaStopReason.MAX_TOKENS.equals(stop)) {
            throw new LlmException("Claude yanıtı yarıda kesildi (max_tokens)");
        }
        String text = message.content().stream()
                .flatMap(b -> b.text().stream())
                .map(t -> t.text())
                .collect(Collectors.joining());
        if (text.isBlank()) {
            throw new LlmException("Claude metin döndürmedi");
        }
        return text;
    }

    /** Claude'un yapılandırılmış çıktısı, her nesnede "additionalProperties": false ister. */
    @SuppressWarnings("unchecked")
    static Map<String, Object> strict(Map<String, Object> schema) {
        Map<String, Object> copy = new LinkedHashMap<>();
        schema.forEach((k, v) -> {
            if (v instanceof Map<?, ?> m) {
                copy.put(k, strict((Map<String, Object>) m));
            } else if (v instanceof List<?> l) {
                copy.put(k, l.stream().map(x -> x instanceof Map<?, ?> xm ? strict((Map<String, Object>) xm) : x).toList());
            } else {
                copy.put(k, v);
            }
        });
        if ("object".equals(copy.get("type"))) {
            copy.putIfAbsent("additionalProperties", false);
        }
        return copy;
    }
}
