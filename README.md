# Akıllı E-Ticaret Platformu: Akıllı Çarşı

Tasarım Şablonları dersi (2026-2027 Güz) projesi. Spring Boot 3.5, Java 21 ve Spring Cloud Gateway ile geliştirildi.

Akıllı Çarşı, gerçek siparişlerden öğrenen ürün önerileri sunan bir çevrim içi mağaza. Mağaza arayüzünün yanı sıra REST API'si de var.

**Mağaza:** iki uygulamayı başlattıktan sonra **http://localhost:8080** adresini açın.

**Mimari:** Katmanlı Mimari ve API Gateway
**Tasarım desenleri:** Strategy · Factory · State · Observer · Repository

Diyagramlar ve desen gerekçeleri (her desen için "neden kullandım?") burada: **[docs/TASARIM.md](docs/TASARIM.md)**

---

## Proje yapısı

```
akilli-eticaret/
├── gateway/                         API Gateway (port 8080) ve mağaza arayüzü
│   ├── filter/                      RequestLoggingFilter, ApiKeyAuthFilter
│   └── resources/static/            Mağaza: index.html, css/, js/ (app, api, art), fonts/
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
| **http://localhost:8080** | **Mağaza arayüzü (Akıllı Çarşı)** |
| http://localhost:8080/api/... | REST API (gateway üzerinden) |
| http://localhost:8081/swagger-ui.html | Swagger arayüzü (doğrudan servis) |
| http://localhost:8081/h2-console | Veritabanı konsolu (JDBC URL: `jdbc:h2:mem:eticaret`, kullanıcı: `sa`) |

Uygulama açılırken 3 müşteri, 18 ürün ve farklı durumlarda 14 örnek sipariş otomatik olarak yüklenir. Öneri motorunun ilk andan itibaren veriyle çalışabilmesi bu siparişler sayesinde. Veritabanı bellekte tutulur, bu yüzden servis yeniden başlatılınca veriler ilk haline döner.

## Mağazada neler var?

| Ekran | Ne yapılır | Arkasındaki desen |
|---|---|---|
| Ana sayfa, akıllı vitrin | Bir ürün seçilir, onu alanların başka neler aldığı ve her önerinin nedeni gösterilir. "Hepsini sepete ekle" ile paket halinde alınabilir. | Strategy + Factory (öneri algoritmaları) |
| En çok satanlar, katalog | Kategori, arama ve sıralama | Repository |
| Ürün sayfası | Açıklama, stok, adet seçimi, "Bununla birlikte bakılanlar" | Strategy (otomatik geri düşme zinciri) |
| Sepet ve ödeme | Kredi kartı, PayPal veya havale seçilir; her yöntemin ödenecek tutarı anında görünür. | Strategy + Factory (ödeme) |
| Siparişlerim | Sipariş takip çizgisi; yalnızca o durumda izin verilen düğmeler görünür (öde, iptal et, kargoya ver, teslim et). | State |
| Zil simgesi | Her durum değişikliğinde gelen bildirimler | Observer |
| Hesap seçici | Üç demo müşteri arasında geçiş | — |

Sunumda gösterilebilecek bazı akışlar:
- **Kart limiti:** 50.000 TL'nin üzerinde bir sepeti kredi kartıyla ödemeyi deneyin. Banka reddeder ve sipariş "ödeme bekliyor" durumunda kalır. Ardından Siparişlerim sayfasından havaleyle ödeyin.
- **State kuralı:** Kargodaki bir siparişte "İptal et" düğmesi hiç görünmez. Ödenmiş bir siparişte ise görünür.
- **Observer:** Bir siparişi iptal edin. Ürünün stoğu geri artar ve zil simgesinde yeni bildirim belirir.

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
