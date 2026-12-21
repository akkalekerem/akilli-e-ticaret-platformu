package com.eticaret.ai;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Gemini'ye giden isteğin biçimini ve yanıtın okunmasını sahte bir HTTP sunucusuyla doğrular. */
class GeminiClientTest {

    static final String BASE = "https://gemini.test";

    @Test
    void sendsKeyInHeaderAndAsksForJsonThenSkipsThoughtParts() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(new AiProperties.Gemini("test-key", "gemini-x-flash", BASE), builder);

        server.expect(requestTo(BASE + "/v1beta/models/gemini-x-flash:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.systemInstruction.parts[0].text").value("sistem"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("soru"))
                .andExpect(jsonPath("$.generationConfig.responseMimeType").value("application/json"))
                .andExpect(jsonPath("$.generationConfig.responseJsonSchema.type").value("object"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[
                            {"text":"düşünüyorum...","thought":true},
                            {"text":"{\\"ok\\":true}"}]},
                          "finishReason":"STOP"}]}
                        """, MediaType.APPLICATION_JSON));

        String text = client.generateJson("sistem", "soru", Map.of("type", "object"));

        assertThat(text).isEqualTo("{\"ok\":true}");
        server.verify();
    }

    @Test
    void autoModelPicksNewestStableFlashFromTheList() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(new AiProperties.Gemini("k", "auto", BASE), builder);

        server.expect(requestTo(BASE + "/v1beta/models?pageSize=1000"))
                .andRespond(withSuccess("""
                        {"models":[
                          {"name":"models/gemini-2.5-flash","supportedGenerationMethods":["generateContent"]},
                          {"name":"models/gemini-3.5-flash","supportedGenerationMethods":["generateContent"]},
                          {"name":"models/gemini-9-flash-preview","supportedGenerationMethods":["generateContent"]},
                          {"name":"models/gemini-3.5-flash-lite","supportedGenerationMethods":["generateContent"]},
                          {"name":"models/gemini-3.5-pro","supportedGenerationMethods":["generateContent"]},
                          {"name":"models/text-embedding-004","supportedGenerationMethods":["embedContent"]}
                        ]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/v1beta/models/gemini-3.5-flash:generateContent"))
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"{}\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        client.generateJson("s", "u", Map.of());

        assertThat(client.model()).isEqualTo("gemini-3.5-flash");
        assertThat(client.backupModel()).isEqualTo("gemini-3.5-flash-lite");
        server.verify();
    }

    @Test
    void errorFromGeminiBecomesLlmExceptionWithItsMessage() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(new AiProperties.Gemini("bad", "gemini-x-flash", BASE), builder);
        server.expect(requestTo(BASE + "/v1beta/models/gemini-x-flash:generateContent"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":400,\"message\":\"API key not valid.\"}}"));

        assertThatThrownBy(() -> client.generateJson("s", "u", Map.of()))
                .isInstanceOf(LlmException.class)
                .hasMessageContaining("400")
                .hasMessageContaining("API key not valid.");
    }

    @Test
    void thinkingIsKeptLightAndDroppedIfModelRejectsIt() {
        assertThat(GeminiClient.lightThinking("gemini-3.5-flash")).containsEntry("thinkingLevel", "low");
        assertThat(GeminiClient.lightThinking("gemini-2.5-flash")).containsEntry("thinkingBudget", 0);
        assertThat(GeminiClient.lightThinking("gemini-2.0-flash")).isNull();

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(new AiProperties.Gemini("k", "gemini-3-flash", BASE), builder);
        server.expect(requestTo(BASE + "/v1beta/models/gemini-3-flash:generateContent"))
                .andExpect(jsonPath("$.generationConfig.thinkingConfig.thinkingLevel").value("low"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"Unknown name thinkingLevel\"}}"));
        server.expect(requestTo(BASE + "/v1beta/models/gemini-3-flash:generateContent"))
                .andExpect(jsonPath("$.generationConfig.thinkingConfig").doesNotExist())
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"{}\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.generateJson("s", "u", Map.of())).isEqualTo("{}");
        server.verify();
    }

    @Test
    void overloadedModelFallsBackToBackupModel() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(new AiProperties.Gemini("k", "gemini-x-flash", BASE), builder);
        server.expect(requestTo(BASE + "/v1beta/models/gemini-x-flash:generateContent"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"The model is overloaded.\"}}"));
        server.expect(requestTo(BASE + "/v1beta/models/gemini-2.5-flash:generateContent"))
                .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"{\\\"ok\\\":1}\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.generateJson("s", "u", Map.of())).isEqualTo("{\"ok\":1}");
        server.verify();
    }

    @Test
    void invalidKeyIsNotRetriedWithBackup() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(new AiProperties.Gemini("k", "gemini-x-flash", BASE), builder);
        server.expect(requestTo(BASE + "/v1beta/models/gemini-x-flash:generateContent"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"message\":\"API key not valid.\"}}"));
        assertThatThrownBy(() -> client.generateJson("s", "u", Map.of())).isInstanceOf(LlmException.class);
        server.verify();   // ikinci (yedek) istek yapılmadı
    }

    @Test
    void stableFlashFilterAndVersionOrdering() {
        assertThat(GeminiClient.isStableFlash("gemini-2.5-flash")).isTrue();
        assertThat(GeminiClient.isStableFlash("gemini-2.5-flash-preview-05-20")).isFalse();
        assertThat(GeminiClient.chooseNewest(List.of("gemini-2.5-flash", "gemini-3-flash", "gemini-2.0-flash")))
                .contains("gemini-3-flash");
    }
}
