package com.eticaret.service;

import com.eticaret.ai.AiAssistant;
import com.eticaret.ai.FakeLlmClient;
import com.eticaret.ai.LlmClient;
import com.eticaret.domain.Product;
import com.eticaret.dto.SmartSearchResponse;
import com.eticaret.dto.SmartSearchResponse.Hit;
import com.eticaret.pattern.search.AiSearchStrategy;
import com.eticaret.pattern.search.KeywordSearchStrategy;
import com.eticaret.pattern.search.QueryAnalyzer;
import com.eticaret.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SmartSearchServiceTest {

    static final List<Product> CATALOG = List.of(
            product(1L, "Dizüstü Bilgisayar", "Elektronik", "32999", 5, "Ders ve kod için hafif."),
            product(2L, "Bluetooth Kulaklık", "Elektronik", "2499", 10, "Gürültü engelleme."),
            product(3L, "Laptop Çantası", "Aksesuar", "799", 10, "Dizüstü bilgisayarlar için."),
            product(4L, "Tablet", "Elektronik", "14499", 0, "Stokta yok."));

    static Product product(Long id, String name, String cat, String price, int stock, String desc) {
        Product p = new Product(name, cat, desc, new BigDecimal(price), stock);
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }

    static SmartSearchService service(LlmClient client) {
        ProductRepository repo = Mockito.mock(ProductRepository.class);
        Mockito.when(repo.findAll()).thenReturn(CATALOG);
        AiAssistant ai = new AiAssistant(client, new ObjectMapper());
        return new SmartSearchService(repo, List.of(new AiSearchStrategy(ai), new KeywordSearchStrategy()), ai);
    }

    @Test
    void parsesBudgetsWrittenInDifferentWays() {
        assertThat(QueryAnalyzer.parseBudget("20 bine kadar")).contains(new BigDecimal("20000"));
        assertThat(QueryAnalyzer.parseBudget("20 bin TL'ye kadar")).contains(new BigDecimal("20000"));
        assertThat(QueryAnalyzer.parseBudget("en fazla 15.000 TL")).contains(new BigDecimal("15000"));
        assertThat(QueryAnalyzer.parseBudget("3000 liralık kulaklık")).contains(new BigDecimal("3000"));
        assertThat(QueryAnalyzer.parseBudget("512 GB SSD'li 14 inç laptop")).isEmpty();
    }

    @Test
    void aiAnswerIsValidatedAgainstTheCatalog() {
        // 99 katalogda yok, 4 stokta yok, 1 tekrar ediyor -> hepsi elenmeli
        FakeLlmClient llm = FakeLlmClient.answering("""
                {"summary":"Okul için şunlar iyi.","items":[
                  {"id":1,"reason":"Ders için hafif"},
                  {"id":99,"reason":"uydurma"},
                  {"id":4,"reason":"stokta yok"},
                  {"id":1,"reason":"tekrar"},
                  {"id":3,"reason":"Bilgisayarı korur"}]}
                """);
        SmartSearchResponse r = service(llm).search("okul için bilgisayar ve çanta");

        assertThat(r.mode()).isEqualTo("AI");
        assertThat(r.items()).extracting(Hit::id).containsExactly(1L, 3L);
        assertThat(r.items().get(0).reason()).isEqualTo("Ders için hafif");
        assertThat(llm.userPrompts.get(0)).contains("<istek>okul için bilgisayar ve çanta</istek>");
    }

    @Test
    void aiAnswerOverBudgetIsDropped() {
        FakeLlmClient llm = FakeLlmClient.answering("""
                {"summary":"x","items":[{"id":1,"reason":"pahalı"},{"id":2,"reason":"uygun"}]}""");
        SmartSearchResponse r = service(llm).search("5000 TL altı bir şey");
        assertThat(r.items()).extracting(Hit::id).containsExactly(2L);
    }

    @Test
    void whenAiFailsRuleBasedSearchStillAnswers() {
        SmartSearchResponse r = service(FakeLlmClient.failing()).search("kulaklığı olan bir şey");
        assertThat(r.mode()).isEqualTo("RULES");
        assertThat(r.items()).extracting(Hit::id).containsExactly(2L);
    }

    @Test
    void rulesRespectBudgetAndSkipOutOfStock() {
        SmartSearchResponse r = service(FakeLlmClient.failing()).search("dizüstü bilgisayar için 1000 TL");
        // Bilgisayar bütçeyi aşar; çanta açıklamasında "dizüstü bilgisayar" geçtiği için bulunur
        assertThat(r.items()).extracting(Hit::id).containsExactly(3L);
        assertThat(r.budget()).isEqualByComparingTo("1000");
    }

    @Test
    void everydayWordsLikePcAndGameFindTheLaptop() {
        SmartSearchResponse r = service(FakeLlmClient.failing()).search("okul ve oyun oynamak için PC arıyorum");
        assertThat(r.items()).isNotEmpty();
        assertThat(r.items().get(0).id()).isEqualTo(1L);
        assertThat(r.items().get(0).reason()).contains("pc");
    }

    @Test
    void onlyBudgetGivenListsWhatFits() {
        SmartSearchResponse r = service(FakeLlmClient.failing()).search("3000 TL");
        assertThat(r.items()).extracting(Hit::id).containsExactly(2L, 3L);
    }
}
