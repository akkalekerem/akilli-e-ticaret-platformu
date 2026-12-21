# Akıllı E-Ticaret Platformu

Tasarım Şablonları dersi (2026-2027 Güz) projesi. Spring Boot 3.5 · Java 21 · Spring Cloud Gateway.

**Mimari:** Katmanlı Mimari ve API Gateway
**Tasarım desenleri:** Strategy · Factory · State · Observer · Repository

Diyagramlar ve desen gerekçeleri (her desen için "neden kullandım?") burada: **[docs/TASARIM.md](docs/TASARIM.md)**

---

## Proje yapısı

```
akilli-eticaret/
├── gateway/                         API Gateway (port 8080)
│   └── filter/                      RequestLoggingFilter, ApiKeyAuthFilter
├── ecommerce-service/               İş servisi (port 8081)
│   └── com.eticaret
│       ├── controller/              Sunum katmanı (REST)
│       ├── service/                 İş katmanı
│       ├── repository/              Veri katmanı             ← REPOSITORY
│       ├── domain/                  Entity'ler (Order, Product, ...)
│       ├── dto/                     İstek ve yanıt nesneleri
│       ├── pattern/
│       │   ├── payment/             Ödeme yöntemleri          ← STRATEGY + FACTORY
│       │   ├── recommendation/      Öneri algoritmaları       ← STRATEGY + FACTORY
│       │   ├── state/               Sipariş durumları         ← STATE
│       │   └── observer/            Stok, bildirim, fatura    ← OBSERVER
│       ├── exception/               Hata tipleri ve global hata yönetimi
│       └── config/                  Demo verisi, Swagger
└── docs/TASARIM.md                  Dokümantasyon ve diyagramlar
```

## Çalıştırma

Gereken: Java 21 ve Maven 3.9 veya üzeri.

```bash
mvn clean package
```

İki ayrı terminalde:

```bash
java -jar ecommerce-service/target/ecommerce-service-1.0.0.jar
```

```bash
java -jar gateway/target/gateway-1.0.0.jar
```

| Adres | Açıklama |
|---|---|
| http://localhost:8080/api/... | **Gateway**: istemcinin kullandığı adres |
| http://localhost:8081/swagger-ui.html | Swagger arayüzü (doğrudan servis) |
| http://localhost:8081/h2-console | Veritabanı konsolu (JDBC URL: `jdbc:h2:mem:eticaret`, kullanıcı: `sa`) |

Uygulama açılırken 3 müşteri, 10 ürün ve 7 örnek sipariş otomatik olarak yüklenir. Öneri motorunun ilk andan itibaren veriyle çalışabilmesi bu siparişler sayesinde.

Testleri çalıştırmak için:

```bash
mvn test
```

## API

`GET` istekleri herkese açıktır. `POST` istekleri gateway üzerinden gönderilirken `X-API-KEY: demo-key-123` başlığı gerekir. Anahtar `GATEWAY_API_KEY` ortam değişkeniyle değiştirilebilir.

| Metot | Yol | Açıklama |
|---|---|---|
| GET | `/api/products?q=&category=` | Ürünleri listele, ara veya filtrele |
| GET | `/api/products/{id}` | Ürün detayı |
| POST | `/api/products` | Ürün ekle |
| GET | `/api/customers` | Müşteriler |
| POST | `/api/orders` | Sipariş oluştur |
| GET | `/api/orders/{id}` | Sipariş detayı (`allowedActions` alanı dahil) |
| GET | `/api/orders?customerId=` | Müşterinin siparişleri |
| POST | `/api/orders/{id}/pay` | Öde: `{"method":"CREDIT_CARD" \| "PAYPAL" \| "BANK_TRANSFER"}` |
| POST | `/api/orders/{id}/ship` | Kargoya ver |
| POST | `/api/orders/{id}/deliver` | Teslim et |
| POST | `/api/orders/{id}/cancel` | İptal et (stok iade edilir) |
| GET | `/api/recommendations?productId=&type=&limit=` | Ürün önerisi |
| GET | `/api/notifications?recipient=` | Gönderilen bildirimler (Observer çıktısı) |

## Demo senaryosu

Sunumda her deseni sırayla göstermek için kullanılabilecek komutlar:

```bash
curl "localhost:8080/api/recommendations?productId=1&limit=4"
```

Bu çağrı laptop için öneri getirir. `strategiesUsed` alanında hangi stratejilerin çalıştığı görünür (Strategy + Factory).

```bash
curl -X POST localhost:8080/api/orders -H "Content-Type: application/json" -d '{"customerId":2,"items":[{"productId":6,"quantity":1}]}'
```

API anahtarı olmadan gönderildiği için **401** döner (API Gateway).

```bash
curl -X POST localhost:8080/api/orders -H "X-API-KEY: demo-key-123" -H "Content-Type: application/json" -d '{"customerId":2,"items":[{"productId":6,"quantity":1}]}'
```

Sipariş oluşur ve `status` alanı `PENDING_PAYMENT` olur. Yanıttaki `id` değerini sonraki adımlarda kullanın (ilk çalıştırmada `8`).

```bash
curl -X POST localhost:8080/api/orders/8/pay -H "X-API-KEY: demo-key-123" -H "Content-Type: application/json" -d '{"method":"BANK_TRANSFER"}'
```

Havale ile ödenir. `amountCharged` alanında %3 indirimli tutar görünür (Strategy). Durum `PAID` olur (State).

```bash
curl -X POST localhost:8080/api/orders/8/deliver -H "X-API-KEY: demo-key-123"
```

Sipariş henüz kargolanmadığı için **409** döner: "PAID durumundaki siparişte teslim işlemi yapılamaz" (State).

```bash
curl "localhost:8080/api/notifications?recipient=mehmet@example.com"
```

Her durum değişikliğinde oluşturulan bildirimleri listeler (Observer).
