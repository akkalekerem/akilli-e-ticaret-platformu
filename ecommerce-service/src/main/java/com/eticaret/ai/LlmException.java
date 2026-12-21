package com.eticaret.ai;

/** Yapay zekâ çağrısı başarısız oldu (ağ, kota, geçersiz anahtar, reddedilen istek...). */
public class LlmException extends RuntimeException {

    /** Aynı istek başka bir modelle denenebilir mi? (zaman aşımı, aşırı yük, kota) */
    private final boolean retryable;

    public LlmException(String message) {
        this(message, false);
    }

    public LlmException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public boolean isRetryable() {
        return retryable;
    }

    public LlmException(String message, Throwable cause) {
        super(message, cause);
        this.retryable = false;
    }
}
