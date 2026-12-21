package com.eticaret.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml'deki "ai" bölümü. Anahtarlar ortam değişkenlerinden gelir
 * (GEMINI_API_KEY, ANTHROPIC_API_KEY); koda ya da GitHub'a asla yazılmaz.
 */
@ConfigurationProperties("ai")
public record AiProperties(String provider, Integer timeoutSeconds, Gemini gemini, Claude claude) {

    public AiProperties {
        provider = provider == null || provider.isBlank() ? "gemini" : provider.trim().toLowerCase();
        timeoutSeconds = timeoutSeconds == null ? 25 : timeoutSeconds;
        gemini = gemini == null ? new Gemini(null, null, null) : gemini;
        claude = claude == null ? new Claude(null, null) : claude;
    }

    public record Gemini(String apiKey, String model, String baseUrl) {
        public Gemini {
            model = model == null || model.isBlank() ? "auto" : model.trim();
            baseUrl = baseUrl == null || baseUrl.isBlank() ? "https://generativelanguage.googleapis.com" : baseUrl;
        }
    }

    public record Claude(String apiKey, String model) {
        public Claude {
            model = model == null || model.isBlank() ? "claude-opus-5-5" : model.trim();
        }
    }
}
