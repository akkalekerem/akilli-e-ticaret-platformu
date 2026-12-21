package com.eticaret.controller;

import com.eticaret.domain.Customer;
import com.eticaret.domain.Product;
import com.eticaret.repository.CustomerRepository;
import com.eticaret.repository.NotificationRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Uçtan uca: Controller -> Service -> Factory/Strategy -> State -> Observer -> Repository. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class OrderFlowIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired CustomerRepository customers;
    @Autowired ProductRepository products;
    @Autowired NotificationRepository notifications;

    Long customerId;
    Long laptopId;
    Long mouseId;
    Long bagId;

    @BeforeEach
    void setUp() {
        customerId = customers.save(new Customer("Ayşe", "ayse@test.com")).getId();
        laptopId = products.save(new Product("Laptop", "Elektronik", new BigDecimal("1000.00"), 10)).getId();
        mouseId = products.save(new Product("Mouse", "Elektronik", new BigDecimal("100.00"), 10)).getId();
        bagId = products.save(new Product("Çanta", "Aksesuar", new BigDecimal("200.00"), 10)).getId();
    }

    private long createOrder(String itemsJson) throws Exception {
        String body = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + customerId + ",\"items\":" + itemsJson + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*?\"id\":(\\d+).*", "$1"));
    }

    @Test
    void fullOrderLifecycle() throws Exception {
        long id = createOrder("[{\"productId\":" + laptopId + ",\"quantity\":2}]");
        assertThat(products.findById(laptopId).orElseThrow().getStock()).isEqualTo(8);

        mvc.perform(post("/api/orders/" + id + "/pay").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"PAYPAL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.amountCharged").value(2040.00))
                .andExpect(jsonPath("$.allowedActions[0]").value("ship"));

        mvc.perform(post("/api/orders/" + id + "/ship")).andExpect(jsonPath("$.status").value("SHIPPED"));
        mvc.perform(post("/api/orders/" + id + "/cancel")).andExpect(status().isConflict());
        mvc.perform(post("/api/orders/" + id + "/deliver")).andExpect(jsonPath("$.status").value("DELIVERED"));

        // Observer: CREATED, PAID, SHIPPED, DELIVERED -> 4 bildirim
        assertThat(notifications.findByRecipientOrderBySentAtDesc("ayse@test.com")).hasSize(4);
    }

    @Test
    void cancellingRestoresStock() throws Exception {
        long id = createOrder("[{\"productId\":" + mouseId + ",\"quantity\":3}]");
        assertThat(products.findById(mouseId).orElseThrow().getStock()).isEqualTo(7);

        mvc.perform(post("/api/orders/" + id + "/cancel")).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(products.findById(mouseId).orElseThrow().getStock()).isEqualTo(10);
    }

    @Test
    void insufficientStockRejectsWholeOrder() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":" + customerId + ",\"items\":["
                                + "{\"productId\":" + mouseId + ",\"quantity\":1},"
                                + "{\"productId\":" + laptopId + ",\"quantity\":99}]}"))
                .andExpect(status().isConflict());
        // Transaction geri alındı: ilk kalemin stoğu da düşmemeli
        assertThat(products.findById(mouseId).orElseThrow().getStock()).isEqualTo(10);
    }

    @Test
    void failedPaymentKeepsOrderPending() throws Exception {
        products.save(new Product("Sunucu", "Elektronik", new BigDecimal("75000.00"), 1));
        Long serverId = products.findByNameContainingIgnoreCase("Sunucu").get(0).getId();
        long id = createOrder("[{\"productId\":" + serverId + ",\"quantity\":1}]");

        mvc.perform(post("/api/orders/" + id + "/pay").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CREDIT_CARD\"}"))
                .andExpect(status().isPaymentRequired());
        mvc.perform(get("/api/orders/" + id)).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    void recommendationsUseFrequentlyBoughtTogetherThenFallBack() throws Exception {
        long o1 = createOrder("[{\"productId\":" + laptopId + ",\"quantity\":1},{\"productId\":" + bagId + ",\"quantity\":1}]");
        mvc.perform(post("/api/orders/" + o1 + "/pay").contentType(MediaType.APPLICATION_JSON)
                .content("{\"method\":\"BANK_TRANSFER\"}"));

        mvc.perform(get("/api/recommendations").param("productId", laptopId.toString()).param("limit", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].name").value("Çanta"))
                .andExpect(jsonPath("$.products[0].source").value("FREQUENTLY_BOUGHT_TOGETHER"))
                .andExpect(jsonPath("$.products[1].name").value("Mouse"))
                .andExpect(jsonPath("$.products[1].source").value("SAME_CATEGORY"))
                .andExpect(jsonPath("$.strategiesUsed[0]").value("FREQUENTLY_BOUGHT_TOGETHER"))
                .andExpect(jsonPath("$.strategiesUsed[1]").value("SAME_CATEGORY"));
    }
}
