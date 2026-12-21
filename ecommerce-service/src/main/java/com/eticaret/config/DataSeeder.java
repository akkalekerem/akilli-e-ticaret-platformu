package com.eticaret.config;

import com.eticaret.domain.Customer;
import com.eticaret.domain.OrderStatus;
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
import java.util.Arrays;
import java.util.List;

/**
 * Demo verisi: müşteriler, ürünler ve öneri motorunun öğrenebilmesi için geçmiş siparişler.
 * Siparişler OrderService üzerinden oluşturulur; yani stok düşer, durumlar State deseniyle
 * ilerler ve Observer'lar (bildirim, fatura) gerçekten çalışır.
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
        Customer ayse = c.get(0), mehmet = c.get(1), zeynep = c.get(2);

        Product laptop = product("Dizüstü Bilgisayar 14\"", "Elektronik", "32999.90", 15,
                "16 GB bellek, 512 GB SSD ve tam gün pil. Ders, kod ve sunum için hafif bir iş makinesi.");
        Product phone = product("Akıllı Telefon", "Elektronik", "24999.00", 20,
                "6,1 inç ekran, çift kamera ve hızlı şarj. Günlük kullanım için dengeli bir model.");
        Product tablet = product("Tablet 11\"", "Elektronik", "14499.00", 12,
                "Not almak, okumak ve film izlemek için 11 inç ekran. Kalem desteği var.");
        Product watch = product("Akıllı Saat", "Elektronik", "6999.00", 25,
                "Adım, nabız ve uyku takibi. Telefon bildirimlerini bileğinize getirir.");
        Product headphones = product("Bluetooth Kulaklık", "Elektronik", "2499.00", 70,
                "Aktif gürültü engelleme ve 30 saat pil. Kütüphanede de, otobüste de sessizlik.");
        Product mouse = product("Kablosuz Mouse", "Elektronik", "449.90", 100,
                "Sessiz tıklama, tek pille aylarca kullanım. USB alıcısı gövdenin içinde saklanır.");
        Product keyboard = product("Mekanik Klavye", "Elektronik", "1899.00", 40,
                "Kahverengi switch, Türkçe Q düzeni ve arka aydınlatma.");
        Product monitor = product("27\" Monitör", "Elektronik", "8999.00", 18,
                "27 inç QHD panel. İki pencereyi yan yana açmak için yeterli alan.");
        Product webcam = product("Web Kamerası", "Elektronik", "1299.00", 35,
                "1080p görüntü ve dahili mikrofon. Online derslerde net görünürsünüz.");
        Product bag = product("Laptop Çantası", "Aksesuar", "799.00", 60,
                "15 inçe kadar dizüstü bilgisayarlar için, su itici kumaş ve yastıklı bölme.");
        Product hub = product("USB-C Hub", "Aksesuar", "1199.00", 50,
                "HDMI, 3 USB-A ve kart okuyucu. Tek kabloyla masaüstü kurulumu.");
        Product phoneCase = product("Telefon Kılıfı", "Aksesuar", "299.90", 200,
                "Darbe emici kenarlar, ince gövde. Kablosuz şarjı engellemez.");
        Product powerbank = product("Powerbank 20.000 mAh", "Aksesuar", "899.00", 80,
                "Telefonu dört kez doldurur. USB-C ile hem şarj eder hem şarj olur.");
        Product mousepad = product("Mousepad XL", "Aksesuar", "249.90", 120,
                "90 x 40 cm, klavye ve mouse'u birlikte taşıyan kaymaz taban.");
        Product patternsBook = product("Tasarım Desenleri", "Kitap", "650.00", 30,
                "Strategy'den Observer'a, nesne yönelimli tasarımın klasik desenleri örneklerle.");
        Product cleanCode = product("Temiz Kod", "Kitap", "540.00", 30,
                "Okunabilir, test edilebilir ve değiştirilebilir kod yazma alışkanlıkları.");
        Product architecture = product("Yazılım Mimarisi Temelleri", "Kitap", "720.00", 25,
                "Katmanlı mimariden mikroservislere, mimari kararları gerekçeleriyle anlatır.");
        Product refactoring = product("Refactoring", "Kitap", "590.00", 25,
                "Çalışan kodu bozmadan iyileştirmenin adım adım yöntemleri.");

        productRepository.saveAll(List.of(laptop, phone, tablet, watch, headphones, mouse, keyboard, monitor,
                webcam, bag, hub, phoneCase, powerbank, mousepad, patternsBook, cleanCode, architecture,
                refactoring));

        // Örüntüler: laptop alanlar mouse + çanta + hub alıyor; telefon alanlar kılıf + kulaklık + powerbank;
        // monitör alanlar klavye + webcam; kitaplar birlikte alınıyor.
        order(mehmet, PaymentMethod.BANK_TRANSFER, OrderStatus.DELIVERED, laptop, mouse, bag);
        order(zeynep, PaymentMethod.PAYPAL, OrderStatus.DELIVERED, laptop, mouse, hub);
        order(mehmet, PaymentMethod.CREDIT_CARD, OrderStatus.DELIVERED, laptop, bag);
        order(zeynep, PaymentMethod.CREDIT_CARD, OrderStatus.DELIVERED, phone, phoneCase, headphones);
        order(mehmet, PaymentMethod.PAYPAL, OrderStatus.DELIVERED, phone, phoneCase, powerbank);
        order(zeynep, PaymentMethod.CREDIT_CARD, OrderStatus.SHIPPED, phone, phoneCase);
        order(mehmet, PaymentMethod.CREDIT_CARD, OrderStatus.DELIVERED, monitor, keyboard, webcam);
        order(zeynep, PaymentMethod.BANK_TRANSFER, OrderStatus.DELIVERED, monitor, keyboard, mousepad);
        order(mehmet, PaymentMethod.CREDIT_CARD, OrderStatus.DELIVERED, patternsBook, cleanCode, refactoring);
        order(zeynep, PaymentMethod.PAYPAL, OrderStatus.DELIVERED, patternsBook, architecture);
        order(mehmet, PaymentMethod.CREDIT_CARD, OrderStatus.PAID, tablet, watch);

        // Ayşe'nin geçmişi: her durumdan bir sipariş, "Siparişlerim" sayfası dolu görünsün.
        order(ayse, PaymentMethod.CREDIT_CARD, OrderStatus.DELIVERED, patternsBook, cleanCode);
        order(ayse, PaymentMethod.PAYPAL, OrderStatus.SHIPPED, headphones, phoneCase);
        order(ayse, PaymentMethod.CREDIT_CARD, OrderStatus.CANCELLED, watch);
    }

    private void order(Customer customer, PaymentMethod method, OrderStatus target, Product... products) {
        List<OrderItemRequest> items = Arrays.stream(products)
                .map(pr -> new OrderItemRequest(pr.getId(), 1)).toList();
        Long id = orderService.createOrder(new CreateOrderRequest(customer.getId(), items)).id();
        if (target == OrderStatus.CANCELLED) {
            orderService.cancelOrder(id);
            return;
        }
        if (target == OrderStatus.PENDING_PAYMENT) {
            return;
        }
        orderService.payOrder(id, method);
        if (target == OrderStatus.SHIPPED || target == OrderStatus.DELIVERED) {
            orderService.shipOrder(id);
        }
        if (target == OrderStatus.DELIVERED) {
            orderService.deliverOrder(id);
        }
    }

    private static Product product(String name, String category, String price, int stock, String description) {
        return new Product(name, category, description, new BigDecimal(price), stock);
    }
}
