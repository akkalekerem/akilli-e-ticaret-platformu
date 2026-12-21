package com.eticaret.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Testlerde gerçek bir modele gitmeden, önceden yazılmış cevabı döndüren sahte istemci. */
public class FakeLlmClient implements LlmClient {

    private final String answer;
    private final boolean fail;
    public final List<String> userPrompts = new ArrayList<>();

    private FakeLlmClient(String answer, boolean fail) {
        this.answer = answer;
        this.fail = fail;
    }

    public static FakeLlmClient answering(String json) {
        return new FakeLlmClient(json, false);
    }

    public static FakeLlmClient failing() {
        return new FakeLlmClient(null, true);
    }

    @Override
    public String provider() {
        return "fake";
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public String model() {
        return "fake-1";
    }

    @Override
    public String generateJson(String systemPrompt, String userPrompt, Map<String, Object> jsonSchema) {
        userPrompts.add(userPrompt);
        if (fail) {
            throw new LlmException("bağlantı yok");
        }
        return answer;
    }
}
