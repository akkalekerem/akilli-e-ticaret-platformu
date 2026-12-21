# Akıllı E-Ticaret Platformu: Akıllı Çarşı

Tasarım Şablonları dersi (2026-2027 Güz) projesi. Spring Boot 3.5, Java 21 ve Spring Cloud Gateway ile geliştirildi.

Akıllı Çarşı, gerçek siparişlerden öğrenen ürün önerileri sunan ve **yapay zekâ (Google Gemini) ile doğal dilde arama** yapılabilen bir çevrim içi mağaza. Mağaza arayüzünün yanı sıra REST API'si de var.

Yapay zekâ isteğe bağlıdır: anahtar tanımlanmazsa mağaza kurallı yöntemlerle eksiksiz çalışır. Anahtarı açmak için: **[Yapay zekâyı açmak (Gemini)](#yapay-zekâyı-açmak-gemini)**

**Mağaza:** iki uygulamayı başlattıktan sonra **http://localhost:8080** adresini açın.

**Mimari:** Katmanlı Mimari ve API Gateway
**Tasarım desenleri:** Strategy · Factory · State · Observer · Repository · Adapter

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
│       ├── service/                 İş katmanı (OrderService, SmartSearchService, ...)
│       ├── ai/                      Gemini / Claude bağlantısı  ← ADAPTER + FACTORY
│       ├── repository/              Veri katmanı             ← REPOSITORY
│       ├── domain/                  Entity'ler (Order, Product, ...)
│       ├── dto/                     İstek ve yanıt nesneleri
│       ├── pattern/
│       │   ├── payment/             Ödeme yöntemleri          ← STRATEGY + FACTORY
│       │   ├── recommendation/      Öneri algoritmaları (yapay zekâ dahil) ← STRATEGY + FACTORY
│       │   ├── search/              Doğal dille arama (yapay zekâ, anahtar kelime) ← STRATEGY
│       │   ├── state/               Sipariş durumları         ← STATE
│       │   └── observer/            Stok, bildirim, fatura    ← OBSERVER
│       ├── exception/               Hata tipleri ve global hata yönetimi
│       └── config/                  Demo verisi, Swagger
├── tools/kod-metrikleri/            Kod metrikleri aracı (CC, MI, DIT, bağlaşım)
├── calistir.cmd / calistir.sh       Tek komutla derle ve çalıştır
├── docs/TASARIM.md                  Dokümantasyon ve diyagramlar
└── docs/rapor/                      Final raporu (rapor.html), UML diyagramları, metrik CSV'leri
```

## Çalıştırma

Gereken tek şey **Java 21**. Maven kurmanız gerekmez; proje Maven Wrapper (`mvnw`) ile gelir.

**Tek komutla (önerilen):** Windows'ta `calistir.cmd` dosyasına çift tıklayın. macOS / Linux'ta:

```bash
./calistir.sh
```

Betik projeyi derler, iki uygulamayı sırayla başlatır ve mağaza http://localhost:8080 adresinde açılır.

**Elle:** önce derleyin:

```bash
./mvnw clean package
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

## Yapay zekâyı açmak (Gemini)

Mağaza anahtarsız da çalışır (sağ üstteki rozet "Kurallı mod" der). Gemini'yi açmak için bir **API anahtarı** gerekir. API anahtarı, programınızın Google'ın yapay zekâ servisine "ben bu hesabın sahibiyim" demesini sağlayan gizli bir şifredir.

**1. Anahtarı alın (ücretsiz katman var):**
1. https://aistudio.google.com adresine Google hesabınızla girin.
2. Sol menüden **Get API key** → **Create API key** seçin.
3. Çıkan anahtarı kopyalayın (`AIza...` ile başlar).

**2. Anahtarı IntelliJ'e verin (koda YAZMAYIN):**
1. Üst menüden **Run → Edit Configurations…** açın.
2. Soldan **EcommerceApplication** yapılandırmasını seçin.
3. **Environment variables** kutusuna şunu yazın: `GEMINI_API_KEY=AIza...buraya-anahtariniz`
   (Kutu görünmüyorsa **Modify options → Environment variables**.)
4. **OK** deyip `EcommerceApplication`'ı yeniden başlatın.

Terminalden çalıştırıyorsanız:

```bash
GEMINI_API_KEY=AIza...buraya-anahtariniz java -jar ecommerce-service/target/ecommerce-service-1.0.0.jar
```

**3. Kontrol:** http://localhost:8080 açın. Asistan kutusundaki rozet **"Yapay zekâ açık: Gemini · gemini-…"** demeli. Bir örnek isteğe tıklayın; sonuçların üstünde "Gemini seçti" etiketi çıkar ve her ürünün altında modelin gerekçesi görünür. Ürün sayfalarında da "Yapay zekâ önerisi" etiketli kartlar çıkar.

> ⚠️ **Anahtar bir şifredir.** Asla koda, `application.yml`'a ya da GitHub'a koymayın; bu depo herkese açık. Yanlışlıkla paylaşırsanız AI Studio'dan silip yenisini oluşturun.
>
> Modele yalnızca ürün kataloğu ve kullanıcının yazdığı arama cümlesi gönderilir; müşteri bilgisi gönderilmez. Ücretsiz katmanın kullanım ve veri koşullarını AI Studio'da kontrol edin.

**Diğer ayarlar (isteğe bağlı ortam değişkenleri):**

| Değişken | Varsayılan | Açıklama |
|---|---|---|
| `GEMINI_API_KEY` | (boş) | Gemini anahtarı. Boşsa yapay zekâ kapalı. |
| `GEMINI_MODEL` | `auto` | Belirli bir model adı (ör. `gemini-2.5-flash`). `auto`: anahtarın erişebildiği en güncel kararlı Flash modeli seçilir. |
| `AI_PROVIDER` | `gemini` | `claude` yapılırsa Anthropic Claude kullanılır. |
| `ANTHROPIC_API_KEY` | (boş) | Claude anahtarı (ücretli, https://console.anthropic.com). |
| `CLAUDE_MODEL` | `claude-opus-5-5` | Claude modeli. |
| `AI_TIMEOUT_SECONDS` | `40` | Modelden yanıt bekleme süresi. |

Anahtar geçersizse ya da internet yoksa rozet "anahtarı geçersiz / yanıt vermedi · kurallı aramaya geçildi" der, mağaza kurallı yöntemle çalışmaya devam eder ve 30 saniye sonra yapay zekâyı yeniden dener. Ana model geç kalırsa ya da aşırı yüklüyse aynı istek önce daha hafif bir yedek modelle (ör. flash-lite) denenir. Ayrıntılar (prompt yapısı, değerlendirme ölçütleri): [docs/TASARIM.md, bölüm 12](docs/TASARIM.md#12-yapay-zekâ-entegrasyonu-llm).

## Mağazada neler var?

| Ekran | Ne yapılır | Arkasındaki desen |
|---|---|---|
| **Alışveriş asistanı** | "Okul için 35 bine kadar bilgisayar, yanına da çanta" gibi kendi cümlenizle arayın. Gemini katalogdan ürün seçer ve her birinin neden uygun olduğunu yazar. Anahtar yoksa cümleden bütçe ve anahtar kelimeler çıkarılarak kurallı arama yapılır. | Adapter (Gemini/Claude) + Factory |
| Ana sayfa, akıllı vitrin | Bir ürün seçilir, onu alanların başka neler aldığı ve her önerinin nedeni gösterilir. "Hepsini sepete ekle" ile paket halinde alınabilir. | Strategy + Factory (öneri algoritmaları) |
| En çok satanlar, katalog | Kategori, arama ve sıralama | Repository |
| Ürün sayfası | Açıklama, stok, adet seçimi, "Bununla birlikte bakılanlar": önce yapay zekânın gerekçeli önerileri, sonra satış verisine dayalı öneriler | Strategy (yapay zekâ → birlikte alınanlar → aynı kategori → çok satanlar zinciri) |
| Sepet ve ödeme | Kredi kartı, PayPal veya havale seçilir; her yöntemin ödenecek tutarı anında görünür. | Strategy + Factory (ödeme) |
| Siparişlerim | Sipariş takip çizgisi; yalnızca o durumda izin verilen düğmeler görünür (öde, iptal et, kargoya ver, teslim et). | State |
| Zil simgesi | Her durum değişikliğinde gelen bildirimler | Observer |
| Hesap seçici | Üç demo müşteri arasında geçiş | — |

Sunumda gösterilebilecek bazı akışlar:
- **Kart limiti:** 50.000 TL'nin üzerinde bir sepeti kredi kartıyla ödemeyi deneyin. Banka reddeder ve sipariş "ödeme bekliyor" durumunda kalır. Ardından Siparişlerim sayfasından havaleyle ödeyin.
- **State kuralı:** Kargodaki bir siparişte "İptal et" düğmesi hiç görünmez. Ödenmiş bir siparişte ise görünür.
- **Observer:** Bir siparişi iptal edin. Ürünün stoğu geri artar ve zil simgesinde yeni bildirim belirir.

Testleri çalıştırmak için (kapsam raporu: `ecommerce-service/target/site/jacoco/index.html`):

```bash
./mvnw test
```

Kod metriklerini ölçmek için (sonuç CSV olarak yazdırılır):

```bash
tools/kod-metrikleri/olc.sh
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
| GET | `/api/recommendations?productId=&type=&limit=&useAi=` | Ürün önerisi (`useAi=true`: önce yapay zekâ) |
| GET | `/api/assistant/status` | Yapay zekâ durumu: `AI`, `RULES` (anahtar yok) ya da `PAUSED` (geçici hata) |
| POST | `/api/assistant/search` | Doğal dille arama: `{"query":"3 bin TL altı kulaklık"}` |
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

Sipariş oluşur ve `status` alanı `PENDING_PAYMENT` olur. Yanıttaki `id` değerini sonraki adımlarda kullanın (ilk çalıştırmada `15`).

```bash
curl -X POST localhost:8080/api/orders/15/pay -H "X-API-KEY: demo-key-123" -H "Content-Type: application/json" -d '{"method":"BANK_TRANSFER"}'
```

Havale ile ödenir. `amountCharged` alanında %3 indirimli tutar görünür (Strategy). Durum `PAID` olur (State).

```bash
curl -X POST localhost:8080/api/orders/15/deliver -H "X-API-KEY: demo-key-123"
```

Sipariş henüz kargolanmadığı için **409** döner: "PAID durumundaki siparişte teslim işlemi yapılamaz" (State).

```bash
curl "localhost:8080/api/notifications?recipient=mehmet@example.com"
```

Her durum değişikliğinde oluşturulan bildirimleri listeler (Observer).

```bash
curl -X POST localhost:8080/api/assistant/search -H "X-API-KEY: demo-key-123" -H "Content-Type: application/json" -d '{"query":"Okul için 35 bine kadar bilgisayar, yanına da çanta"}'
```

Doğal dille arama (Adapter). Anahtar varsa `mode` alanı `AI` olur ve her ürünle birlikte modelin gerekçesi (`reason`) gelir; anahtar yoksa `RULES` olur ve bütçe (35.000) ile anahtar kelimelere göre kurallı arama yapılır.
