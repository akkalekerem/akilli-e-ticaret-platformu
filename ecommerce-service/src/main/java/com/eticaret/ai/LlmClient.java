package com.eticaret.ai;

import java.util.Map;

/**
 * ADAPTER deseni - Gemini ve Claude'un API'leri birbirinden çok farklıdır
 * (istek gövdesi, kimlik doğrulama, yanıt biçimi). Her sağlayıcı için yazılan bir
 * adaptör, onları bu tek ve sade arayüze çevirir. Uygulamanın geri kalanı hangi
 * modelin kullanıldığını bilmez; sağlayıcı değiştirmek bir ayar değişikliğidir.
 */
public interface LlmClient {

    /** "gemini" ya da "claude". */
    String provider();

    /** Anahtar tanımlı mı? Tanımlı değilse sistem kurallı moda düşer. */
    boolean isConfigured();

    /** Kullanılan modelin adı (bilinmiyorsa "?"). */
    String model();

    /**
     * Modele bir sistem talimatı ve kullanıcı mesajı gönderir; verilen JSON şemasına
     * uyan bir JSON metni döndürür. Hata olursa {@link LlmException} fırlatır.
     */
    String generateJson(String systemPrompt, String userPrompt, Map<String, Object> jsonSchema);
}
