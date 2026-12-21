# Akıllı E-Ticaret Platformu: Tasarım Dokümanı

Tasarım Şablonları dersi proje dokümantasyonu.
Akış: **Uygulama → Tasarım Desenleri → Mimari**

> Diyagramlar GitHub'da doğrudan görünür. Rapora eklemek için PNG halleri `docs/diagrams/` klasöründe.

---

## 1. Problem Tanımı

Küçük ve orta ölçekli bir çevrim içi mağazanın ürünlerini listeleyen, sipariş alan, ödeme yöntemine göre farklı tahsilat yapan, siparişin yaşam döngüsünü (ödeme → kargo → teslim / iptal) kurallı biçimde yöneten ve müşteriye ürün önerisi sunan bir arka uç (backend) sistemi.

Projede üç tasarım problemi öne çıkıyor:

1. **Değişen davranışlar:** Ödeme yöntemleri ve öneri algoritmaları zamanla artacak. Her yeni yöntem mevcut kodu değiştirmeden eklenebilmeli.
2. **Durum kuralları:** "Kargodaki sipariş iptal edilemez", "ödenmemiş sipariş kargolanamaz" gibi kurallar kodun her yerine dağılmamalı.
3. **Yan etkiler:** Bir sipariş durumu değiştiğinde stok, bildirim ve fatura gibi birden fazla iş tetikleniyor. Sipariş mantığı bunların hepsine doğrudan bağımlı olmamalı.

## 2. Gereksinimler

### Fonksiyonel gereksinimler

| # | Gereksinim |
|---|---|
| F1 | Ürünler listelenebilir, ada göre aranabilir, kategoriye göre filtrelenebilir. |
| F2 | Yeni ürün eklenebilir. |
| F3 | Müşteri birden fazla kalemli sipariş oluşturabilir. Stok yetersizse sipariş bütünüyle reddedilir. |
| F4 | Sipariş Kredi Kartı, PayPal veya Havale ile ödenebilir. Her yöntemin kendi ücret kuralı vardır (PayPal +%2, Havale −%3, kartta 50.000 TL limit). |
| F5 | Sipariş durumları: `PENDING_PAYMENT → PAID → SHIPPED → DELIVERED`. `PENDING_PAYMENT` ve `PAID` durumlarından `CANCELLED` durumuna geçilebilir. |
| F6 | İptal edilen siparişin ürünleri stoğa geri döner. |
| F7 | Her durum değişikliğinde müşteriye bildirim gider. Ödeme alındığında fatura kesilir. |
| F8 | Sistem bir ürün için öneri listesi üretir ("bunu alanlar şunu da aldı", aynı kategori, en çok satanlar). |

### Fonksiyonel olmayan gereksinimler

| # | Gereksinim |
|---|---|
| NF1 | **Genişletilebilirlik:** Yeni bir ödeme yöntemi veya öneri algoritması eklemek mevcut sınıfları değiştirmemeli (Open/Closed). |
| NF2 | **Güvenlik:** Veri değiştiren istekler kimlik doğrulamadan geçmeli, ve bu kontrol tek bir noktada yapılmalı. |
| NF3 | **Tutarlılık:** Sipariş oluşturma işlemi atomik olmalı (transaction). Hata olursa stok değişiklikleri geri alınmalı. |
| NF4 | **Test edilebilirlik:** İş kuralları veritabanından bağımsız olarak birim testiyle doğrulanabilmeli. |
| NF5 | **İzlenebilirlik:** Her isteğe bir korelasyon kimliği verilmeli ve istek süresi loglanmalı. |

---

## 3. Mimari Yaklaşım ve Gerekçesi

**Seçilen yapı:** Katmanlı Mimari (Layered Architecture) ve önünde bir **API Gateway**.

```
İstemci → API Gateway (8080) → ecommerce-service (8081): Controller → Service → Repository → Veritabanı
```

### Neden tam mikroservis değil?

| Kriter | Katmanlı + Gateway (seçilen) | Tam mikroservis |
|---|---|---|
| Geliştirme maliyeti (tek kişi) | Düşük | Yüksek (servis başına ayrı proje, ayrı veritabanı, mesajlaşma) |
| Dağıtık transaction | Gerekmez. Tek veritabanında `@Transactional` yeterli (NF3). | Saga gerekir |
| Kimlik doğrulama ve loglama tek noktada | Var (Gateway) | Var (Gateway) |
| Mikroservise geçiş | Kolay. Gateway zaten var, paketler servis sınırlarına göre ayrılmış durumda. | — |

Gateway'i baştan eklemenin nedeni şu: istemciler yalnızca gateway adresini biliyor. İleride örneğin öneri motoru ayrı bir servise taşınırsa, gateway'e yeni bir route eklemek yeterli olur ve istemci hiçbir şey fark etmez.

### Katmanların sorumlulukları

| Katman | Paket | Sorumluluk | Bağımlı olduğu katman |
|---|---|---|---|
| Sunum | `controller` | HTTP isteğini alır, doğrular (`@Valid`), DTO döner | Service |
| İş | `service` | İş akışı, transaction sınırı, desenlerin koordinasyonu | Repository, pattern |
| Alan | `domain`, `pattern` | Entity'ler ve iş kuralları (stok, durum geçişleri) | — |
| Veri | `repository` | Veritabanı erişimi | Domain |

**Kural:** Her katman yalnızca bir alttaki katmanı tanır. Controller hiçbir zaman repository'yi doğrudan çağırmaz.

---

## 4. Mimari Diyagram

```mermaid
flowchart LR
    Client["Tarayıcı<br/>Akıllı Çarşı mağaza arayüzü<br/>(HTML, CSS, JavaScript)"]

    subgraph GW["API Gateway :8080"]
        direction TB
        UI["Statik dosyalar<br/>index.html, css, js"]
        F1["RequestLoggingFilter<br/>Korelasyon ID + süre"]
        F2["ApiKeyAuthFilter<br/>POST/PUT/DELETE için X-API-KEY"]
        R["Route: /api/** → :8081"]
        F1 --> F2 --> R
    end

    subgraph SVC["ecommerce-service :8081 (Katmanlı Mimari)"]
        direction TB
        C["Controller Katmanı<br/>Product · Order · Recommendation<br/>Customer · Notification"]
        S["Service Katmanı<br/>OrderService · ProductService<br/>RecommendationService"]
        P["Desenler<br/>Strategy · Factory · State · Observer"]
        RP["Repository Katmanı<br/>Spring Data JPA"]
        C --> S
        S --> P
        S --> RP
        P --> RP
    end

    DB[("H2 / PostgreSQL")]

    Client -->|"GET /"| UI
    Client -->|"/api/** (JSON)"| F1
    R --> C
    RP --> DB
```

---

## 5. UML Sınıf Diyagramı

```mermaid
classDiagram
    direction TB

    class Order {
        -Long id
        -OrderStatus status
        -BigDecimal totalAmount
        -PaymentMethod paymentMethod
        +addItem(OrderItem)
        +getState() OrderState
        +transitionTo(OrderState)
        +canPerform(String) boolean
        +pay(PaymentMethod, String, BigDecimal)
        +ship()
        +deliver()
        +cancel()
    }
    class OrderItem {
        -int quantity
        -BigDecimal unitPrice
        +lineTotal() BigDecimal
    }
    class Product {
        -String name
        -String category
        -BigDecimal price
        -int stock
        +decreaseStock(int)
        +increaseStock(int)
    }
    class Customer {
        -String name
        -String email
    }
    Order "1" *-- "1..*" OrderItem
    OrderItem "*" --> "1" Product
    Order "*" --> "1" Customer

    %% ---------- STATE ----------
    class OrderState {
        <<interface>>
        +status() OrderStatus
        +allowedActions() List~String~
        +pay(Order)
        +ship(Order)
        +deliver(Order)
        +cancel(Order)
    }
    class PendingPaymentState
    class PaidState
    class ShippedState
    class DeliveredState
    class CancelledState
    OrderState <|.. PendingPaymentState
    OrderState <|.. PaidState
    OrderState <|.. ShippedState
    OrderState <|.. DeliveredState
    OrderState <|.. CancelledState
    Order ..> OrderState : işlemleri devreder

    %% ---------- STRATEGY + FACTORY (Ödeme) ----------
    class PaymentStrategy {
        <<interface>>
        +method() PaymentMethod
        +pay(BigDecimal) PaymentResult
    }
    class CreditCardPayment
    class PayPalPayment
    class BankTransferPayment
    class PaymentStrategyFactory {
        -Map~PaymentMethod, PaymentStrategy~ strategies
        +create(PaymentMethod) PaymentStrategy
    }
    PaymentStrategy <|.. CreditCardPayment
    PaymentStrategy <|.. PayPalPayment
    PaymentStrategy <|.. BankTransferPayment
    PaymentStrategyFactory o--> PaymentStrategy

    %% ---------- STRATEGY + FACTORY (Öneri) ----------
    class RecommendationStrategy {
        <<interface>>
        +type() RecommendationType
        +recommend(RecommendationContext) List~Product~
    }
    class FrequentlyBoughtTogetherStrategy
    class SameCategoryStrategy
    class PopularProductsStrategy
    class RecommendationStrategyFactory {
        +create(RecommendationType) RecommendationStrategy
    }
    RecommendationStrategy <|.. FrequentlyBoughtTogetherStrategy
    RecommendationStrategy <|.. SameCategoryStrategy
    RecommendationStrategy <|.. PopularProductsStrategy
    RecommendationStrategyFactory o--> RecommendationStrategy

    %% ---------- OBSERVER ----------
    class OrderObserver {
        <<interface>>
        +onOrderEvent(OrderEvent)
    }
    class OrderEventPublisher {
        -List~OrderObserver~ observers
        +subscribe(OrderObserver)
        +unsubscribe(OrderObserver)
        +publish(OrderEvent)
    }
    class StockObserver
    class NotificationObserver
    class InvoiceObserver
    OrderObserver <|.. StockObserver
    OrderObserver <|.. NotificationObserver
    OrderObserver <|.. InvoiceObserver
    OrderEventPublisher o--> OrderObserver

    %% ---------- SERVICE ----------
    class OrderService {
        +createOrder(CreateOrderRequest) OrderResponse
        +payOrder(Long, PaymentMethod) OrderResponse
        +shipOrder(Long) OrderResponse
        +deliverOrder(Long) OrderResponse
        +cancelOrder(Long) OrderResponse
    }
    class RecommendationService {
        +recommend(Long, RecommendationType, int) RecommendationResponse
    }
    class OrderRepository {
        <<interface>>
    }
    class ProductRepository {
        <<interface>>
    }
    OrderService --> PaymentStrategyFactory
    OrderService --> OrderEventPublisher
    OrderService --> OrderRepository
    OrderService --> ProductRepository
    RecommendationService --> RecommendationStrategyFactory
```

---

## 6. Tasarım Desenleri: "Neden kullandım?"

### 6.1 Strategy: Ödeme yöntemleri ve öneri algoritmaları

**Nerede:** `pattern/payment/PaymentStrategy` (+3 uygulama), `pattern/recommendation/RecommendationStrategy` (+3 uygulama)

**Problem:** Her ödeme yönteminin kuralı farklı: kartın limiti var, PayPal hizmet bedeli alıyor, havalede indirim var. Desen kullanmasaydım `OrderService` içinde şöyle bir kod olurdu:

```java
if (method == CREDIT_CARD) { if (amount > 50000) ...; }
else if (method == PAYPAL) { charged = amount * 1.02; }
else if (method == BANK_TRANSFER) { charged = amount * 0.97; }
```

Her yeni yöntemde bu `if` zinciri uzar ve `OrderService` değişmek zorunda kalır.

**Neden kullandım?**
- Her yöntem kendi sınıfında duruyor, yani tek sorumluluk (SRP) korunuyor.
- Yeni bir yöntem (örneğin kripto) eklemek için yalnızca `CryptoPayment implements PaymentStrategy` yazılıyor. `OrderService` ve diğer sınıflar değişmiyor (OCP, NF1).
- Her strateji ayrı ayrı test edilebiliyor (`PaymentStrategyTest`).
- Öneri motorunda da aynı gerekçe geçerli. "Akıllı" kısım ileride bir LLM ya da ML modeliyle değiştirilmek istenirse `LlmRecommendationStrategy` yazmak yeterli.

### 6.2 Factory: Strateji nesnesinin seçimi

**Nerede:** `PaymentStrategyFactory`, `RecommendationStrategyFactory`

**Problem:** Strategy kullanılsa bile, istemciden gelen `"PAYPAL"` metnini doğru nesneye çeviren bir karar noktası gerekiyor. Bu karar servisin içinde verilirse servis yine tüm somut sınıfları tanımak zorunda kalır.

**Neden kullandım?**
- Nesne oluşturma ve seçme sorumluluğu tek bir sınıfta toplanıyor. Servis yalnızca `factory.create(method)` çağırıyor ve somut sınıf adlarını bilmiyor.
- Factory, Spring'in `List<PaymentStrategy>` enjeksiyonunu kullanıyor. Yeni bir `@Component` strateji eklendiğinde factory'nin kendisi de değişmiyor.
- Desteklenmeyen bir yöntem istendiğinde hata tek yerden, tutarlı biçimde veriliyor.

### 6.3 State: Sipariş yaşam döngüsü

**Nerede:** `pattern/state/OrderState` ve beş durum sınıfı, `Order.getState()`

```mermaid
stateDiagram-v2
    [*] --> PENDING_PAYMENT : sipariş oluşturuldu
    PENDING_PAYMENT --> PAID : pay
    PENDING_PAYMENT --> CANCELLED : cancel
    PAID --> SHIPPED : ship
    PAID --> CANCELLED : cancel (iade)
    SHIPPED --> DELIVERED : deliver
    DELIVERED --> [*]
    CANCELLED --> [*]
```

**Problem:** Her işlem için "şu anki durumda buna izin var mı?" kontrolü gerekiyor. Desensiz hali şöyle olurdu:

```java
void cancel(Order o) {
    if (o.status == SHIPPED || o.status == DELIVERED || o.status == CANCELLED) throw ...;
    ...
}
// ship(), deliver(), pay() için de benzer kontroller
```

Yeni bir durum eklendiğinde (örneğin `RETURNED`) bu kontrollerin hepsini bulup tek tek güncellemek gerekir.

**Neden kullandım?**
- Her durum kendi izin verdiği geçişleri biliyor. `OrderState` arayüzündeki varsayılan metotlar her işlemi yasaklıyor, durum sınıfı yalnızca izin verdiği işlemi override ediyor. Bu yüzden "unutulan kontrol" diye bir risk kalmıyor: izin verilmeyen her şey otomatik olarak reddediliyor.
- Durum geçiş kuralları servis katmanında değil, alan modelinde duruyor. Kurallar veritabanı olmadan birim testiyle doğrulanabiliyor (`OrderStateTest`, NF4).
- `allowedActions()` sayesinde istemci, hangi butonların gösterileceğini doğrudan API yanıtından öğrenebiliyor.

### 6.4 Observer: Sipariş olaylarına tepki veren yan işler

**Nerede:** `OrderEventPublisher` (Subject), `OrderObserver` ve `StockObserver`, `NotificationObserver`, `InvoiceObserver`

**Problem:** Sipariş iptal edildiğinde stok iade edilmeli ve müşteriye bildirim gitmeli. Ödeme alındığında fatura kesilmeli. Desensiz hali şöyle olurdu:

```java
order.cancel();
stockService.restore(order);
notificationService.send(order);
// ileride: loyaltyService.revoke(order); analyticsService.track(order); ...
```

Bu durumda `OrderService` her yan işe doğrudan bağımlı olur ve her yeni ihtiyaçta değişmesi gerekir.

**Neden kullandım?**
- `OrderService` yalnızca `publish(event)` çağırıyor; kimin dinlediğini bilmiyor (gevşek bağlılık).
- Yeni bir yan iş (örneğin sadakat puanı) için yalnızca yeni bir `OrderObserver` sınıfı yazılıyor ve `OrderService` değişmiyor.
- Gözlemciler aynı transaction içinde çalışıyor. Örneğin iptal sırasında stok iadesi başarısız olursa iptal işlemi de geri alınıyor (NF3).
- **Mikroservise geçişte:** Bu yapı ileride Kafka veya RabbitMQ ile Event-Driven Architecture'a dönüştürülebilir. Gözlemciler ayrı servislere taşınır, `publish()` ise bir mesaj kuyruğuna yazar.

### 6.5 Repository: Veri erişimi

**Nerede:** `repository/` paketi (Spring Data JPA arayüzleri)

**Neden kullandım?**
- Servis katmanı SQL veya JPA ayrıntılarını bilmiyor. "En çok satan ürünler" gibi karmaşık sorgular bile repository içinde ve isim verilmiş bir metot olarak duruyor (`findBestSellingProductIds`).
- Veritabanı değişirse (H2'den PostgreSQL'e) servis kodu değişmiyor.
- Testlerde repository'ler kolayca mock'lanabiliyor ya da gerçek bir in-memory veritabanıyla değiştirilebiliyor.

### 6.6 API Gateway (mimari desen)

**Nerede:** `gateway` modülü (Spring Cloud Gateway)

**Neden kullandım?**
- İstemci için tek bir giriş noktası sağlıyor. Arkadaki servis yapısı değişse de istemci etkilenmiyor.
- Kimlik doğrulama (`ApiKeyAuthFilter`) ve loglama/korelasyon kimliği (`RequestLoggingFilter`) gibi kesişen işler (cross-cutting concerns) tek bir yerde toplanıyor (NF2, NF5). Bu işler her serviste ayrı ayrı tekrarlanmıyor.

### 6.7 Desenlerin birlikte çalışması

`OrderService.payOrder()` metodu beş deseni tek bir akışta bir araya getiriyor:

```java
PaymentStrategy strategy = paymentStrategyFactory.create(method);   // Factory
PaymentResult result = strategy.pay(order.getTotalAmount());         // Strategy
order.pay(method, result.transactionId(), result.amountCharged());   // State
eventPublisher.publish(new OrderEvent(OrderEventType.PAID, order));  // Observer
// order, OrderRepository üzerinden yüklendi                         // Repository
```

---

## 7. Sequence Diyagramı: Sipariş Ödeme

```mermaid
sequenceDiagram
    autonumber
    actor C as İstemci
    participant GW as API Gateway
    participant OC as OrderController
    participant OS as OrderService
    participant OR as OrderRepository
    participant PF as PaymentStrategyFactory
    participant PS as PaymentStrategy<br/>(ör. PayPalPayment)
    participant O as Order
    participant ST as OrderState<br/>(PendingPaymentState)
    participant EP as OrderEventPublisher
    participant OB as Observer'lar<br/>(Notification, Invoice, Stock)

    C->>GW: POST /api/orders/8/pay {method: PAYPAL}<br/>X-API-KEY
    GW->>GW: Korelasyon ID ekle, API anahtarını doğrula
    GW->>OC: isteği yönlendir (:8081)
    OC->>OS: payOrder(8, PAYPAL)
    OS->>OR: findById(8)
    OR-->>OS: Order (PENDING_PAYMENT)
    OS->>O: canPerform("pay")
    O-->>OS: true
    OS->>PF: create(PAYPAL)
    PF-->>OS: PayPalPayment
    OS->>PS: pay(totalAmount)
    PS-->>OS: PaymentResult(success, tx, amount+%2)
    alt ödeme başarısız
        OS-->>OC: PaymentFailedException
        OC-->>C: 402 Payment Required (sipariş PENDING_PAYMENT olarak kalır)
    else ödeme başarılı
        OS->>O: pay(method, tx, amount)
        O->>ST: pay(order)
        ST->>O: transitionTo(PAID)
        OS->>EP: publish(OrderEvent PAID)
        EP->>OB: onOrderEvent(event)
        Note over OB: Notification: bildirim kaydı<br/>Invoice: fatura<br/>Stock: (PAID olayında işlem yapmaz)
        OS-->>OC: OrderResponse
        OC-->>GW: 200 OK
        GW-->>C: 200 OK {status: PAID, allowedActions: [ship, cancel]}
    end
```

## 8. Sequence Diyagramı: Akıllı Ürün Önerisi

```mermaid
sequenceDiagram
    autonumber
    actor C as İstemci
    participant RS as RecommendationService
    participant F as RecommendationStrategyFactory
    participant FBT as FrequentlyBoughtTogether
    participant SC as SameCategory
    participant POP as Popular

    C->>RS: recommend(productId=1, type=null, limit=4)
    RS->>F: create(FREQUENTLY_BOUGHT_TOGETHER)
    F-->>RS: FBT
    RS->>FBT: recommend(ctx)
    FBT-->>RS: [Mouse, Çanta]
    Note over RS: Liste dolmadı (2/4), bir sonraki stratejiye geç
    RS->>F: create(SAME_CATEGORY)
    RS->>SC: recommend(ctx)
    SC-->>RS: [Hub, Klavye, ...]
    Note over RS: Liste doldu (4/4), POPULAR çalıştırılmaz
    RS-->>C: {strategiesUsed:[FBT, SAME_CATEGORY], products:[...]}
```

---

## 9. Test Stratejisi

| Test sınıfı | Tür | Neyi doğrular |
|---|---|---|
| `OrderStateTest` | Birim | Geçerli ve geçersiz tüm durum geçişleri |
| `PaymentStrategyTest` | Birim | Factory'nin doğru stratejiyi vermesi; her stratejinin ücret kuralı; kart limiti |
| `OrderEventPublisherTest` | Birim | `subscribe`/`unsubscribe` sonrası doğru gözlemcilerin bilgilendirilmesi |
| `OrderFlowIntegrationTest` | Entegrasyon | Uçtan uca yaşam döngüsü; iptalde stok iadesi; yetersiz stokta transaction'ın geri alınması; başarısız ödemede siparişin `PENDING_PAYMENT` kalması; öneri stratejileri arasında geri düşme (fallback) zinciri |

Toplam 15 test var ve hepsi geçiyor (`mvn test`).

## 10. Mağaza Arayüzü

Mağaza (Akıllı Çarşı), gateway'in `static/` klasöründen sunulan sade bir HTML, CSS ve JavaScript uygulaması. Derleme adımı ya da Node.js gerektirmez; tarayıcı tüm API isteklerini aynı adrese, yani gateway'e gönderir.

| Arayüz öğesi | Kullandığı uç nokta | Gösterdiği desen |
|---|---|---|
| Akıllı vitrin, "Bununla birlikte bakılanlar", sepetteki öneriler | `GET /api/recommendations` | Strategy + Factory. Her ürünün yanındaki etiket (`source` alanı), onu hangi stratejinin önerdiğini söyler. |
| Ödeme yöntemi kartları | `POST /api/orders/{id}/pay` | Strategy. Ücret ve indirim önizlemesi arayüzde gösterilir, gerçek tutarı sunucudaki strateji hesaplar. |
| Sipariş takip çizgisi ve işlem düğmeleri | `GET /api/orders` (`status`, `allowedActions`) | State. Arayüz kural bilmez; hangi düğmenin görüneceğine `allowedActions` alanına bakarak karar verir. |
| Zil simgesi | `GET /api/notifications` | Observer |

Arayüzün desenlerle ilişkisi şu: `allowedActions` sayesinde iş kuralları (örneğin "kargodaki sipariş iptal edilemez") yalnızca sunucuda, `OrderState` sınıflarında yaşar. Arayüzde aynı kuralın bir kopyası yok, bu yüzden kural değişirse arayüz de kendiliğinden doğru davranır.

## 11. Geliştirme Fikirleri

- **LLM tabanlı öneri:** `LlmRecommendationStrategy`. Müşterinin geçmiş siparişleri prompt'a verilir ve model öneri üretir. Mevcut kodda değişiklik gerekmez (Strategy + Factory sayesinde).
- **Mikroservise geçiş:** Öneri motoru ayrı bir servise taşınır ve gateway'e yeni bir route eklenir. Observer olayları Kafka'ya taşınır (Event-Driven).
- **JWT:** `ApiKeyAuthFilter` yerine JWT doğrulaması.
- **PostgreSQL:** Yalnızca `application.yml` değişir (Repository deseni sayesinde).
