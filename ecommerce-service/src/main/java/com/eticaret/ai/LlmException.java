package com.eticaret.ai;

/** Yapay zekâ çağrısı başarısız oldu (ağ, kota, geçersiz anahtar, reddedilen istek...). */
public class LlmException extends RuntimeException {
    public LlmException(String message) {
        super(message);
    }

    public LlmException(String message, Throwable cause) {
        super(message, cause);
    }
}
