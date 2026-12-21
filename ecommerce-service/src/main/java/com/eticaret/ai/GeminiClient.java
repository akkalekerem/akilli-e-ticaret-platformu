package com.eticaret.ai;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Google Gemini adaptörü. Gemini REST API'sini (v1beta generateContent) doğrudan çağırır.
 * - Anahtar "x-goog-api-key" başlığında gider (URL'ye yazılmaz, loglara düşmez).
 * - Yanıtın JSON olması "responseMimeType" + "responseJsonSchema" ile zorlanır.
 * - Model adı verilmezse ("auto"), anahtarın erişebildiği modeller listelenir ve
 *   en güncel kararlı "Flash" modeli seçilir; böylece model adları değişse de kod çalışır.
 */
public class GeminiClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    private static final String FALLBACK_MODEL = "gemini-2.5-flash";
    private static final Pattern VERSION = Pattern.compile("gemini-(\\d+)(?:\\.(\\d+))?");
    private static final List<String> EXCLUDED = List.of(
            "preview", "exp", "tts", "image", "live", "lite", "audio", "embedding", "thinking", "native");

    private final AiProperties.Gemini props;
    private final RestClient http;
    private volatile String resolvedModel;
    private volatile boolean thinkingEnabled = true;
    /** Ana model geç kalırsa / aşırı yüklüyse denenecek daha hafif model (ör. flash-lite). */
    private volatile String backupModel;

    public GeminiClient(AiProperties.Gemini props, Duration timeout) {
        this(props, RestClient.builder()
                .baseUrl(props.baseUrl())
                // Süre ikiye bölünür: ana model yetişmezse kalan sürede yedek model denenir.
                .requestFactory(requestFactory(timeout.dividedBy(2))));
    }

    /** Testlerde sahte sunucu bağlamak için. */
    GeminiClient(AiProperties.Gemini props, RestClient.Builder builder) {
        this.props = props;
        this.http = builder.baseUrl(props.baseUrl()).build();
        if (!"auto".equalsIgnoreCase(props.model())) {
            resolvedModel = stripPrefix(props.model());
            backupModel = resolvedModel.equals(FALLBACK_MODEL) ? null : FALLBACK_MODEL;
        }
    }

    /**
     * Klasik HttpURLConnection (HTTP/1.1) kullanılır. Java'nın yeni HttpClient'ı HTTP/2 ile
     * bağlanır; bazı ev ağlarında / antivirüs yazılımlarında bu bağlantı kesilip
     * "Request cancelled" hatası verebiliyor.
     */
    private static SimpleClientHttpRequestFactory requestFactory(Duration timeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(timeout);
        return factory;
    }

    @Override
    public String provider() {
        return "gemini";
    }

    @Override
    public boolean isConfigured() {
        return props.apiKey() != null && !props.apiKey().isBlank();
    }

    @Override
    public String model() {
        return resolvedModel != null ? resolvedModel : "auto";
    }

    String backupModel() {
        return backupModel;
    }

    @Override
    public String generateJson(String systemPrompt, String userPrompt, Map<String, Object> jsonSchema) {
        String model = resolveModel();
        try {
            return generateWith(model, systemPrompt, userPrompt, jsonSchema);
        } catch (LlmException e) {
            String backup = backupModel;
            if (!e.isRetryable() || backup == null || backup.equals(model)) {
                throw e;
            }
            log.warn("{} yanıt vermedi ({}); yedek model {} deneniyor", model, e.getMessage(), backup);
            try {
                return generateWith(backup, systemPrompt, userPrompt, jsonSchema);
            } catch (LlmException second) {
                throw new LlmException(e.getMessage() + " | yedek " + backup + ": " + second.getMessage(),
                        second.isRetryable());
            }
        }
    }

    private String generateWith(String model, String systemPrompt, String userPrompt, Map<String, Object> jsonSchema) {
        Map<String, Object> thinking = thinkingEnabled ? lightThinking(model) : null;
        try {
            return call(model, systemPrompt, userPrompt, jsonSchema, thinking);
        } catch (LlmException e) {
            // Model "düşünme" ayarını tanımıyorsa (400), bir daha göndermeden tekrar dene.
            if (thinking != null && e.getMessage().startsWith("Gemini 400") && e.getMessage().toLowerCase().contains("think")) {
                log.info("Model {} düşünme ayarını desteklemiyor; ayarsız deneniyor", model);
                thinkingEnabled = false;
                return call(model, systemPrompt, userPrompt, jsonSchema, null);
            }
            throw e;
        }
    }

    /**
     * Yeni Gemini modelleri cevap vermeden önce uzun uzun "düşünür"; bu da yanıtı
     * dakikalarca geciktirebilir. Katalogdan ürün seçmek basit bir iş olduğu için
     * düşünme en aza indirilir: Gemini 3 ve sonrası için thinkingLevel=low,
     * 2.5 Flash için thinkingBudget=0.
     */
    static Map<String, Object> lightThinking(String model) {
        int[] v = version(model);
        if (v[0] >= 3) {
            return Map.of("thinkingLevel", "low");
        }
        if (v[0] == 2 && v[1] == 5) {
            return Map.of("thinkingBudget", 0);
        }
        return null;
    }

    private String call(String model, String systemPrompt, String userPrompt, Map<String, Object> jsonSchema,
                        Map<String, Object> thinking) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))));
        body.put("contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", userPrompt)))));
        // maxOutputTokens verilmez: "düşünen" modellerde düşünme de bu sınıra sayılır ve cevap yarıda kalabilir.
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("responseMimeType", "application/json");
        config.put("responseJsonSchema", jsonSchema);
        if (thinking != null) {
            config.put("thinkingConfig", thinking);
        }
        body.put("generationConfig", config);

        long start = System.currentTimeMillis();
        JsonNode response;
        try {
            response = http.post()
                    .uri("/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", props.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            int code = e.getStatusCode().value();
            boolean busy = code == 429 || code >= 500;   // kota / aşırı yük: başka model deneyebilir
            throw new LlmException("Gemini " + code + " döndü (" + model + "): " + shortError(e), busy);
        } catch (RestClientException e) {
            boolean timeout = e.getMostSpecificCause() instanceof java.net.SocketTimeoutException;
            throw new LlmException("Gemini'ye ulaşılamadı (" + model + "): " + describe(e), timeout);
        }
        log.info("Gemini ({}) {} ms'de yanıt verdi", model, System.currentTimeMillis() - start);
        return extractText(response);
    }

    /** candidates[0].content.parts[] içindeki metinleri birleştirir; "thought" parçalarını atlar. */
    static String extractText(JsonNode response) {
        if (response == null) {
            throw new LlmException("Gemini boş yanıt döndü");
        }
        JsonNode candidate = response.path("candidates").path(0);
        if (candidate.isMissingNode()) {
            String blocked = response.path("promptFeedback").path("blockReason").asText("");
            throw new LlmException("Gemini yanıt üretmedi" + (blocked.isEmpty() ? "" : " (" + blocked + ")"));
        }
        StringBuilder text = new StringBuilder();
        for (JsonNode part : candidate.path("content").path("parts")) {
            if (!part.path("thought").asBoolean(false) && part.has("text")) {
                text.append(part.get("text").asText());
            }
        }
        String finish = candidate.path("finishReason").asText("STOP");
        if (text.isEmpty()) {
            throw new LlmException("Gemini metin döndürmedi (finishReason=" + finish + ")");
        }
        if ("MAX_TOKENS".equals(finish)) {
            throw new LlmException("Gemini yanıtı yarıda kesildi (MAX_TOKENS)");
        }
        return text.toString();
    }

    private String resolveModel() {
        String model = resolvedModel;
        if (model != null) {
            return model;
        }
        synchronized (this) {
            if (resolvedModel == null) {
                resolvedModel = discoverModel();
                log.info("Gemini modeli otomatik seçildi: {}", resolvedModel);
            }
            return resolvedModel;
        }
    }

    /** GET /v1beta/models ile listeyi alır ve en yeni kararlı Flash modelini seçer. */
    private String discoverModel() {
        try {
            JsonNode list = http.get()
                    .uri("/v1beta/models?pageSize=1000")
                    .header("x-goog-api-key", props.apiKey())
                    .retrieve()
                    .body(JsonNode.class);
            List<String> candidates = new ArrayList<>();
            List<String> lite = new ArrayList<>();
            if (list != null) {
                for (JsonNode m : list.path("models")) {
                    String name = stripPrefix(m.path("name").asText(""));
                    boolean canGenerate = false;
                    for (JsonNode method : m.path("supportedGenerationMethods")) {
                        canGenerate |= "generateContent".equals(method.asText());
                    }
                    if (canGenerate && isStableFlash(name)) {
                        candidates.add(name);
                    } else if (canGenerate && isStableFlash(name.replace("-lite", ""))) {
                        lite.add(name);
                    }
                }
            }
            String primary = chooseNewest(candidates).orElse(FALLBACK_MODEL);
            backupModel = chooseNewest(lite)
                    .or(() -> candidates.stream().filter(n -> !n.equals(primary)).findFirst())
                    .orElse(null);
            log.info("Yedek Gemini modeli: {}", backupModel);
            return primary;
        } catch (RestClientResponseException e) {
            throw new LlmException("Gemini model listesi alınamadı (" + e.getStatusCode().value() + "): " + shortError(e));
        } catch (RestClientException e) {
            throw new LlmException("Gemini'ye ulaşılamadı: " + describe(e), e);
        }
    }

    /** Ağ hatasını okunur hale getirir: zaman aşımı, DNS, bağlantı reddi... */
    private static String describe(RestClientException e) {
        Throwable cause = e.getMostSpecificCause();
        if (cause instanceof java.net.SocketTimeoutException t) {
            String m = String.valueOf(t.getMessage()).toLowerCase();
            return m.contains("connect")
                    ? "bağlantı kurulamadı (zaman aşımı). Ağ, proxy ya da güvenlik duvarı Google'a erişimi engelliyor olabilir"
                    : "model zamanında yanıt vermedi (okuma zaman aşımı)";
        }
        if (cause instanceof java.net.UnknownHostException) {
            return "adres bulunamadı (internet bağlantısını kontrol edin)";
        }
        return cause.getClass().getSimpleName() + ": " + cause.getMessage();
    }

    static boolean isStableFlash(String name) {
        String n = name.toLowerCase();
        return n.startsWith("gemini-") && n.contains("flash") && EXCLUDED.stream().noneMatch(n::contains);
    }

    /** Sürüm numarası en büyük olanı seçer; eşitlikte en kısa (takma ad) adı tercih eder. */
    static java.util.Optional<String> chooseNewest(List<String> names) {
        return names.stream().max(Comparator
                .comparingInt((String n) -> version(n)[0])
                .thenComparingInt(n -> version(n)[1])
                .thenComparing(Comparator.comparingInt(String::length).reversed()));
    }

    private static int[] version(String name) {
        Matcher m = VERSION.matcher(name);
        if (!m.find()) {
            return new int[]{0, 0};
        }
        return new int[]{Integer.parseInt(m.group(1)), m.group(2) == null ? 0 : Integer.parseInt(m.group(2))};
    }

    private static String stripPrefix(String name) {
        return name.startsWith("models/") ? name.substring("models/".length()) : name;
    }

    private static String shortError(RestClientResponseException e) {
        String body = e.getResponseBodyAsString();
        Matcher m = Pattern.compile("\"message\"\\s*:\\s*\"([^\"]{0,200})").matcher(body);
        return m.find() ? m.group(1) : e.getStatusText();
    }
}
