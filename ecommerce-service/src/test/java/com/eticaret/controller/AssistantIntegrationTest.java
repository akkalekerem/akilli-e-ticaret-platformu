package com.eticaret.controller;

import com.eticaret.domain.Product;
import com.eticaret.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Anahtar yokken asistan uçları çalışır ve kurallı moda düşer. */
@SpringBootTest(properties = {"ai.gemini.api-key=", "ai.claude.api-key="})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext
class AssistantIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ProductRepository products;

    Long headphonesId;

    @BeforeEach
    void setUp() {
        products.deleteAll();
        headphonesId = products.save(new Product("Bluetooth Kulaklık", "Elektronik", "Gürültü engelleme",
                new BigDecimal("2499.00"), 10)).getId();
        products.save(new Product("Laptop", "Elektronik", new BigDecimal("30000.00"), 10));
    }

    @Test
    void statusReportsRulesModeWithoutKey() throws Exception {
        mvc.perform(get("/api/assistant/status"))
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.mode").value("RULES"))
                .andExpect(jsonPath("$.provider").value("gemini"));
    }

    @Test
    void searchFallsBackToRules() throws Exception {
        mvc.perform(post("/api/assistant/search").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"5 bin TL altında kulaklık\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("RULES"))
                .andExpect(jsonPath("$.budget").value(5000))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(headphonesId));
    }

    @Test
    void emptyQueryIsRejected() throws Exception {
        mvc.perform(post("/api/assistant/search").contentType(MediaType.APPLICATION_JSON).content("{\"query\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void useAiWithoutKeySkipsAiStrategy() throws Exception {
        mvc.perform(get("/api/recommendations").param("productId", headphonesId.toString()).param("useAi", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.strategiesUsed[0]").value("SAME_CATEGORY"));
    }
}
