package com.eticaret.config;

import com.eticaret.domain.Customer;
import com.eticaret.domain.Product;
import com.eticaret.dto.CreateOrderRequest;
import com.eticaret.dto.OrderItemRequest;
import com.eticaret.pattern.payment.PaymentMethod;
import com.eticaret.repository.CustomerRepository;
import com.eticaret.repository.ProductRepository;
import com.eticaret.service.OrderService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Demo verisi: müşteriler, ürünler ve öneri motorunun öğrenebilmesi için geçmiş siparişler.
 * Siparişler OrderService üzerinden oluşturulur; yani stok düşer ve Observer'lar çalışır.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final OrderService orderService;

    public DataSeeder(CustomerRepository customerRepository, ProductRepository productRepository,
                      OrderService orderService) {
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.orderService = orderService;
    }

    @Override
    public void run(String... args) {
        if (productRepository.count() > 0) {
            return;
        }
        List<Customer> c = customerRepository.saveAll(List.of(
                new Customer("Ayşe Yılmaz", "ayse@example.com"),
                new Customer("Mehmet Demir", "mehmet@example.com"),
                new Customer("Zeynep Kaya", "zeynep@example.com")));

        List<Product> p = productRepository.saveAll(List.of(
                product("Dizüstü Bilgisayar", "Elektronik", "32999.90", 15),   // 1
                product("Kablosuz Mouse", "Elektronik", "449.90", 100),         // 2
                product("Mekanik Klavye", "Elektronik", "1899.00", 40),         // 3
                product("Laptop Çantası", "Aksesuar", "799.00", 60),            // 4
                product("USB-C Hub", "Aksesuar", "1199.00", 50),                // 5
                product("Akıllı Telefon", "Elektronik", "24999.00", 20),        // 6
                product("Telefon Kılıfı", "Aksesuar", "299.90", 200),           // 7
                product("Bluetooth Kulaklık", "Elektronik", "2499.00", 70),     // 8
                product("Tasarım Desenleri Kitabı", "Kitap", "650.00", 30),     // 9
                product("Temiz Kod Kitabı", "Kitap", "540.00", 30)));           // 10

        // Geçmiş siparişler: laptop alanlar genelde mouse + çanta alıyor, telefon alanlar kılıf + kulaklık.
        order(c.get(0), PaymentMethod.CREDIT_CARD, p.get(0), p.get(1), p.get(3));
        order(c.get(1), PaymentMethod.BANK_TRANSFER, p.get(0), p.get(1), p.get(4));
        order(c.get(2), PaymentMethod.PAYPAL, p.get(0), p.get(3));
        order(c.get(0), PaymentMethod.CREDIT_CARD, p.get(5), p.get(6), p.get(7));
        order(c.get(1), PaymentMethod.PAYPAL, p.get(5), p.get(6));
        order(c.get(2), PaymentMethod.CREDIT_CARD, p.get(8), p.get(9));
        order(c.get(0), PaymentMethod.BANK_TRANSFER, p.get(1), p.get(2));
    }

    private void order(Customer customer, PaymentMethod method, Product... products) {
        List<OrderItemRequest> items = java.util.Arrays.stream(products)
                .map(pr -> new OrderItemRequest(pr.getId(), 1)).toList();
        Long id = orderService.createOrder(new CreateOrderRequest(customer.getId(), items)).id();
        orderService.payOrder(id, method);
    }

    private static Product product(String name, String category, String price, int stock) {
        return new Product(name, category, new BigDecimal(price), stock);
    }
}
