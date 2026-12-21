package com.eticaret.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * Yapay zekâya açılan tek kapı. Görevleri:
 *  - Anahtar yoksa hiç çağrı yapmamak (sistem kurallı modda çalışır).
 *  - Hata olursa uygulamayı düşürmemek: boş sonuç döner, çağıran kurallı yönteme geçer.
 *  - Art arda hata alınırsa kısa bir süre (30 sn) yapay zekâyı denememek; böylece
 *    internet yokken her sayfa açılışı uzun süre beklemez.
 *  - Modelin döndürdüğü metni JSON olarak ayrıştırmak.
 */
@Component
public class AiAssistant {

    private static final Logger log = LoggerFactory.getLogger(AiAssistant.class);
    static final Duration COOLDOWN = Duration.ofSeconds(30);

    private final LlmClient client;
    private final ObjectMapper mapper;
    private final Clock clock;
    private volatile Instant pausedUntil = Instant.MIN;
    private volatile String lastError;

    @Autowired
    public AiAssistant(LlmClient client, ObjectMapper mapper) {
        this(client, mapper, Clock.systemUTC());
    }

    AiAssistant(LlmClient client, ObjectMapper mapper, Clock clock) {
        this.client = client;
        this.mapper = mapper;
        this.clock = clock;
    }

    public boolean isAvailable() {
        return client.isConfigured() && clock.instant().isAfter(pausedUntil);
    }

    public Optional<JsonNode> askJson(String systemPrompt, String userPrompt, Map<String, Object> schema) {
        if (!isAvailable()) {
            return Optional.empty();
        }
        try {
            String text = client.generateJson(systemPrompt, userPrompt, schema);
            JsonNode json = mapper.readTree(stripFences(text));
            lastError = null;
            return Optional.of(json);
        } catch (Exception e) {
            lastError = e.getMessage();
            pausedUntil = clock.instant().plus(COOLDOWN);
            log.warn("Yapay zekâ çağrısı başarısız, kurallı moda geçiliyor: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public AiStatus status() {
        String mode = !client.isConfigured() ? "RULES" : isAvailable() ? "AI" : "PAUSED";
        return new AiStatus(isAvailable(), mode, client.provider(), client.model(), lastError);
    }

    /** Bazı modeller JSON'u ```json ... ``` içine sarar; onu temizler. */
    static String stripFences(String text) {
        String t = text.strip();
        if (t.startsWith("```")) {
            t = t.replaceFirst("^```[a-zA-Z]*\\s*", "").replaceFirst("\\s*```$", "");
        }
        return t;
    }

    /**
     * enabled: şu an yapay zekâ kullanılıyor mu; mode: AI | RULES (anahtar yok) | PAUSED (geçici hata).
     */
    public record AiStatus(boolean enabled, String mode, String provider, String model, String lastError) {
    }
}
