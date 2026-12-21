import { api } from './api.js';
import { productArt, tintClass } from './art.js';

/* =========================================================
   Yardımcılar
   ========================================================= */
const $ = (sel, root = document) => root.querySelector(sel);
const main = $('#main');

const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const money = new Intl.NumberFormat('tr-TR', { style: 'currency', currency: 'TRY' });
const fmt = (n) => money.format(Number(n));
const round2 = (n) => Math.round(n * 100) / 100;
const dateFmt = new Intl.DateTimeFormat('tr-TR', { dateStyle: 'medium', timeStyle: 'short' });
const lower = (s) => s.toLocaleLowerCase('tr-TR');

const REASONS = {
  FREQUENTLY_BOUGHT_TOGETHER: 'Birlikte alınıyor',
  SAME_CATEGORY: 'Aynı kategoriden',
  POPULAR: 'Çok satan',
  AI_SUGGESTED: 'Yapay zekâ önerisi',
};

const PROVIDERS = { gemini: 'Gemini', claude: 'Claude' };

const ASSISTANT_EXAMPLES = [
  'Okul için 35 bine kadar bilgisayar, yanına da çanta',
  'Kütüphanede ders çalışırken dikkatim dağılmasın',
  'Masamı toparlamak istiyorum, 3 bin TL altı',
  'Yazılım öğrenmeye yeni başlıyorum, ne okumalıyım?',
];

// Arka uçtaki ödeme stratejilerinin kurallarının arayüzdeki önizlemesi.
// Gerçek tutarı her zaman sunucu hesaplar; burası yalnızca kullanıcıya önceden gösterir.
const PAYMENT = {
  CREDIT_CARD: { name: 'Kredi kartı', rule: 'Komisyonsuz, tek çekimde en fazla 50.000 TL', charge: (t) => t, limit: 50000 },
  PAYPAL: { name: 'PayPal', rule: '%2 hizmet bedeli eklenir', charge: (t) => round2(t * 1.02) },
  BANK_TRANSFER: { name: 'Havale / EFT', rule: '%3 indirim uygulanır', charge: (t) => round2(t * 0.97) },
};

const STEPS = [
  { status: 'PENDING_PAYMENT', label: 'Sipariş alındı' },
  { status: 'PAID', label: 'Ödendi' },
  { status: 'SHIPPED', label: 'Kargoda' },
  { status: 'DELIVERED', label: 'Teslim edildi' },
];

const HERO_ANCHORS = ['Dizüstü', 'Akıllı Telefon', 'Monitör', 'Tasarım Desenleri'];

const ICON_PLUS = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 5v14M5 12h14"/></svg>';
const ICON_CLOSE = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"/></svg>';
const ICON_CHECK = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12.5l4.5 4.5L19 7.5"/></svg>';

/* =========================================================
   Durum
   ========================================================= */
const state = {
  customers: [],
  customerId: Number(localStorage.getItem('ac.customer')) || null,
  products: [],
  productsById: new Map(),
  cart: loadCart(),
  query: '',
  sort: 'featured',
  heroAnchorId: null,
  ai: null,                                   // /api/assistant/status yanıtı
  assistant: { query: '', busy: false, result: null, error: null },
  notifications: [],
  drawer: { mode: 'cart', method: 'CREDIT_CARD', busy: false, error: null, result: null },
};

function loadCart() {
  try { return JSON.parse(localStorage.getItem('ac.cart')) ?? []; } catch { return []; }
}
function saveCart() {
  localStorage.setItem('ac.cart', JSON.stringify(state.cart));
  renderCartCount();
}

const customer = () => state.customers.find((c) => c.id === state.customerId);
const product = (id) => state.productsById.get(Number(id));
const cartQty = (id) => state.cart.find((l) => l.productId === Number(id))?.qty ?? 0;
const cartTotal = () => round2(state.cart.reduce((sum, l) => sum + (product(l.productId)?.price ?? 0) * l.qty, 0));

async function loadProducts() {
  state.products = await api.products();
  state.productsById = new Map(state.products.map((p) => [p.id, p]));
  // Silinmiş ya da stoğu düşmüş ürünleri sepetten ayıkla
  state.cart = state.cart
    .filter((l) => product(l.productId))
    .map((l) => ({ ...l, qty: Math.min(l.qty, product(l.productId).stock) }))
    .filter((l) => l.qty > 0);
  saveCart();
}

/* =========================================================
   Parçalar
   ========================================================= */
const art = (p, extra = '') => `<div class="art-box ${tintClass(p.category)} ${extra}">${productArt(p)}</div>`;

const reasonChip = (source) => source ? `<span class="reason reason-${source}">${REASONS[source]}</span>` : '';

function stockText(p) {
  if (p.stock === 0) return 'Tükendi';
  if (p.stock <= 5) return `Son ${p.stock} ürün`;
  return '';
}

function addButton(p) {
  const full = cartQty(p.id) >= p.stock;
  const label = p.stock === 0 ? `${p.name} tükendi` : full ? `${p.name}: stoktaki tüm ürünler sepette` : `${p.name} ürününü sepete ekle`;
  return `<button class="add-btn" data-add="${p.id}" aria-label="${esc(label)}" ${p.stock === 0 || full ? 'disabled' : ''}>${ICON_PLUS}</button>`;
}

function productCard(p, source, why) {
  const note = stockText(p);
  return `
    <li class="product-card">
      ${art(p)}
      <div class="card-body">
        <span class="card-cat">${esc(p.category)}</span>
        <h3><a href="#/urun/${p.id}">${esc(p.name)}</a></h3>
        ${source ? `<div>${reasonChip(source)}</div>` : ''}
        ${why ? `<p class="ai-why">${esc(why)}</p>` : ''}
        ${note ? `<span class="stock-note">${note}</span>` : ''}
        <div class="card-foot">
          <span class="price-tag">${fmt(p.price)}</span>
          ${addButton(p)}
        </div>
      </div>
    </li>`;
}

/* =========================================================
   Yönlendirme
   ========================================================= */
function parseRoute() {
  const parts = (location.hash.slice(1) || '/').split('/').filter(Boolean).map(decodeURIComponent);
  if (parts[0] === 'urun') return { name: 'product', id: Number(parts[1]) };
  if (parts[0] === 'siparislerim') return { name: 'orders' };
  if (parts[0] === 'kategori') return { name: 'home', category: parts[1] };
  return { name: 'home', category: null };
}

function setNav(route) {
  const key = route.name === 'orders' ? 'orders' : route.name === 'home' ? (route.category ?? 'all') : null;
  document.querySelectorAll('[data-nav]').forEach((a) => {
    if (a.dataset.nav === key && !(key === 'all' && state.query)) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
}

function render() {
  const route = parseRoute();
  setNav(route);
  if (route.name === 'product') return renderProduct(route.id);
  if (route.name === 'orders') return renderOrders();
  return renderHome(route.category);
}

/* =========================================================
   Ana sayfa
   ========================================================= */
function renderHome(category) {
  const showHero = !category && !state.query;
  main.innerHTML = `
    ${showHero ? assistantHtml() : ''}
    ${showHero ? heroHtml() : ''}
    ${showHero ? `
      <section class="section wrap" aria-labelledby="best-title">
        <div class="section-head">
          <div>
            <h2 id="best-title">En çok satanlar</h2>
            <p>İptal edilmeyen siparişlerdeki satış adedine göre sıralanır.</p>
          </div>
        </div>
        <ol class="bestseller-strip" id="bestsellers">
          ${Array.from({ length: 4 }, () => '<li class="skeleton" style="height:90px"></li>').join('')}
        </ol>
      </section>` : ''}
    <section class="section wrap" id="katalog" aria-labelledby="catalog-title">
      <div id="catalog"></div>
    </section>`;
  renderCatalog(category);
  if (showHero) {
    loadVitrine(state.heroAnchorId ?? heroAnchors()[0]?.id);
    loadBestsellers();
  }
}

/* =========================================================
   Alışveriş asistanı (doğal dille arama)
   ========================================================= */
function aiBadge() {
  const s = state.ai;
  if (!s) return '<span class="ai-badge" id="ai-badge">Durum kontrol ediliyor…</span>';
  const name = PROVIDERS[s.provider] ?? s.provider;
  if (s.mode === 'AI') {
    const model = s.model && s.model !== 'auto' ? ` · ${esc(s.model)}` : '';
    return `<span class="ai-badge ai-on" id="ai-badge">Yapay zekâ açık: ${esc(name)}${model}</span>`;
  }
  if (s.mode === 'PAUSED') {
    const badKey = /api key|anahtar|401|403/i.test(s.lastError ?? '');
    return `<span class="ai-badge ai-paused" id="ai-badge" title="${esc(s.lastError ?? '')}">${esc(name)} ${badKey ? 'anahtarı geçersiz' : 'yanıt vermedi'} · kurallı aramaya geçildi</span>`;
  }
  return `<span class="ai-badge" id="ai-badge" title="Anahtar tanımlanınca yapay zekâ devreye girer">Kurallı mod · yapay zekâ anahtarı yok</span>`;
}

function assistantHtml() {
  const a = state.assistant;
  return `
    <section class="assistant wrap" aria-labelledby="assistant-title">
      <div class="assistant-card">
        <div class="assistant-top">
          <p class="eyebrow">Alışveriş asistanı</p>
          ${aiBadge()}
        </div>
        <h2 id="assistant-title">Ne arıyorsun? Anlat, bulalım.</h2>
        <form class="assistant-form" id="assistant-form">
          <label class="visually-hidden" for="assistant-input">İhtiyacını kendi cümlelerinle yaz</label>
          <input id="assistant-input" maxlength="300" autocomplete="off" value="${esc(a.query)}"
                 placeholder="ör. Okul için 35 bine kadar bilgisayar, yanına da çanta">
          <button class="btn btn-saffron" id="assistant-btn" ${a.busy ? 'disabled' : ''}>${a.busy ? 'Düşünüyor…' : 'Bul'}</button>
        </form>
        <ul class="assistant-examples" aria-label="Örnek istekler">
          ${ASSISTANT_EXAMPLES.map((q) => `<li><button type="button" class="example-chip" data-example="${esc(q)}">${esc(q)}</button></li>`).join('')}
        </ul>
      </div>
      <div id="assistant-result" aria-live="polite">${assistantResultHtml()}</div>
    </section>`;
}

function assistantResultHtml() {
  const { busy, result, error } = state.assistant;
  if (busy) {
    return `<ul class="product-grid assistant-grid">${Array.from({ length: 3 }, () => '<li class="skeleton" style="height:320px"></li>').join('')}</ul>`;
  }
  if (error) return `<div class="notice notice-error"><strong>Asistan yanıt veremedi</strong>${esc(error)}</div>`;
  if (!result) return '';
  const by = result.mode === 'AI'
    ? `${esc(PROVIDERS[result.provider] ?? result.provider)} seçti`
    : 'Kurallı arama';
  return `
    <div class="assistant-answer">
      <p><span class="answer-by ${result.mode === 'AI' ? 'by-ai' : ''}">${by}</span>${esc(result.summary)}</p>
      <button type="button" class="btn btn-ghost btn-sm" data-assistant-clear>Temizle</button>
    </div>
    ${result.mode === 'RULES' && state.ai?.lastError ? `
      <p class="ai-error"><strong>${esc(PROVIDERS[state.ai.provider] ?? state.ai.provider)} hata verdi, bu yüzden kurallı arama yapıldı.</strong>
      Hata mesajı: <code>${esc(state.ai.lastError)}</code></p>` : ''}
    ${result.items.length ? `<ul class="product-grid assistant-grid">
      ${result.items.map((h) => productCard(product(h.id) ?? h, null, h.reason)).join('')}
    </ul>` : ''}`;
}

async function runAssistant(query) {
  const q = query.trim();
  if (!q || state.assistant.busy) return;
  state.assistant = { query: q, busy: true, result: null, error: null };
  paintAssistant();
  try {
    state.assistant.result = await api.smartSearch(q);
  } catch (e) {
    state.assistant.error = e.message;
  }
  state.assistant.busy = false;
  await refreshAiStatus();   // ör. yapay zekâ hata verdiyse rozet ve hata mesajı güncellenir
  paintAssistant();
}

function paintAssistant() {
  const box = $('#assistant-result');
  if (!box) return;
  box.innerHTML = assistantResultHtml();
  const btn = $('#assistant-btn');
  btn.disabled = state.assistant.busy;
  btn.textContent = state.assistant.busy ? 'Düşünüyor…' : 'Bul';
}

async function refreshAiStatus() {
  try {
    state.ai = await api.assistantStatus();
  } catch {
    return;
  }
  const badge = $('#ai-badge');
  if (badge) badge.outerHTML = aiBadge();
}

function heroAnchors() {
  return HERO_ANCHORS.map((n) => state.products.find((p) => p.name.includes(n))).filter(Boolean);
}

function heroHtml() {
  const anchors = heroAnchors();
  return `
    <section class="hero wrap" aria-labelledby="hero-title">
      <div class="hero-grid">
        <div>
          <h1 id="hero-title">Bir ürün seç, yanına ne yakışır biz söyleyelim.</h1>
          <p class="hero-lede">Öneriler gerçek siparişlerden gelir: aynı sepete giren ürünler, aynı raftakiler ve en çok satanlar.</p>
          <div class="anchor-picker">
            <p id="anchor-label">Neye bakıyorsun?</p>
            <ul class="anchor-list" aria-labelledby="anchor-label">
              ${anchors.map((p) => `
                <li><button class="anchor-chip" data-anchor="${p.id}" aria-pressed="false">
                  <span class="chip-art ${tintClass(p.category)}">${productArt(p)}</span>${esc(p.name)}
                </button></li>`).join('')}
            </ul>
          </div>
        </div>
        <div class="vitrine" id="vitrine" aria-live="polite">
          <div class="skeleton" style="height:100%"></div>
        </div>
      </div>
    </section>`;
}

async function loadVitrine(anchorId) {
  const anchor = product(anchorId);
  const box = $('#vitrine');
  if (!anchor || !box) return;
  state.heroAnchorId = anchor.id;
  document.querySelectorAll('[data-anchor]').forEach((b) => b.setAttribute('aria-pressed', String(Number(b.dataset.anchor) === anchor.id)));
  box.classList.add('is-swapping');

  let recs;
  try {
    recs = (await api.recommendations({ productId: anchor.id, limit: 3 })).products;
  } catch (e) {
    box.classList.remove('is-swapping');
    box.innerHTML = `<div class="notice notice-error"><strong>Öneriler yüklenemedi</strong>${esc(e.message)}</div>`;
    return;
  }
  if (state.heroAnchorId !== anchor.id || !$('#vitrine')) return; // bu arada başka ürün seçildi

  const together = recs.some((r) => r.source === 'FREQUENTLY_BOUGHT_TOGETHER');
  const bundle = [anchor, ...recs];
  const total = round2(bundle.reduce((s, p) => s + Number(p.price), 0));

  box.classList.remove('is-swapping');
  box.innerHTML = `
    <div class="vitrine-head">
      ${art(anchor)}
      <div>
        <h2>${together ? `${esc(anchor.name)} alanlar bunları da aldı` : `${esc(anchor.name)} ile iyi gidenler`}</h2>
        <p>${fmt(anchor.price)}, <a href="#/urun/${anchor.id}">ürünü incele</a></p>
      </div>
    </div>
    <ul class="vitrine-list">
      ${recs.map((r) => `
        <li class="vitrine-item">
          ${art(r)}
          <div>
            <a href="#/urun/${r.id}">${esc(r.name)}</a><br>
            ${reasonChip(r.source)}
          </div>
          <span class="price">${fmt(r.price)}</span>
        </li>`).join('') || '<li class="empty">Bu ürün için henüz öneri yok.</li>'}
    </ul>
    <div class="vitrine-foot">
      <p class="bundle-total">${bundle.length} ürün birlikte<strong>${fmt(total)}</strong></p>
      <button class="btn btn-ink" data-add-bundle="${bundle.map((p) => p.id).join(',')}">Hepsini sepete ekle</button>
    </div>`;
}

async function loadBestsellers() {
  const list = $('#bestsellers');
  try {
    const { products } = await api.recommendations({ type: 'POPULAR', limit: 4 });
    if (!$('#bestsellers')) return;
    list.innerHTML = products.map((p, i) => `
      <li class="bestseller">
        ${art(p)}
        <div>
          <span class="rank">${i + 1}.</span>
          <a href="#/urun/${p.id}">${esc(p.name)}</a>
          <span class="price">${fmt(p.price)}</span>
        </div>
      </li>`).join('');
  } catch (e) {
    list.innerHTML = `<li class="notice notice-error">${esc(e.message)}</li>`;
  }
}

function renderCatalog(category) {
  const box = $('#catalog');
  if (!box) return;
  const q = lower(state.query.trim());
  let items = state.products.filter((p) =>
    (!category || p.category === category) &&
    (!q || lower(p.name).includes(q) || lower(p.category).includes(q) || lower(p.description ?? '').includes(q)));

  const sorters = {
    featured: (a, b) => a.id - b.id,
    'price-asc': (a, b) => a.price - b.price,
    'price-desc': (a, b) => b.price - a.price,
    name: (a, b) => a.name.localeCompare(b.name, 'tr'),
  };
  items = [...items].sort(sorters[state.sort]);

  const title = state.query ? `“${esc(state.query)}” için sonuçlar` : category ? esc(category) : 'Tüm ürünler';
  box.innerHTML = `
    <div class="section-head">
      <div>
        <h2 id="catalog-title">${title}</h2>
        <p>${items.length} ürün${category && state.query ? `, ${esc(category)} içinde` : ''}</p>
      </div>
      <div class="toolbar">
        <label for="sort">Sırala</label>
        <select id="sort">
          <option value="featured">Öne çıkanlar</option>
          <option value="price-asc">Fiyat: düşükten yükseğe</option>
          <option value="price-desc">Fiyat: yüksekten düşüğe</option>
          <option value="name">Ada göre</option>
        </select>
      </div>
    </div>
    ${items.length ? `<ul class="product-grid">${items.map((p) => productCard(p)).join('')}</ul>` : `
      <div class="empty">
        <h3>Bu aramayla eşleşen ürün yok</h3>
        <p>Farklı bir kelime deneyin ya da tüm ürünlere göz atın.</p>
        <button class="btn btn-ghost" data-clear-search>Aramayı temizle</button>
      </div>`}`;
  $('#sort').value = state.sort;
}

/* =========================================================
   Ürün sayfası
   ========================================================= */
async function renderProduct(id) {
  let p = product(id);
  if (!p) {
    try { p = await api.product(id); } catch {
      main.innerHTML = `<div class="wrap section"><div class="empty"><h3>Ürün bulunamadı</h3><p>Bu ürün kaldırılmış olabilir.</p><a class="btn btn-ghost" href="#/">Ana sayfaya dön</a></div></div>`;
      return;
    }
  }
  let qty = 1;
  const left = () => p.stock - cartQty(p.id);
  const stockClass = p.stock === 0 ? 'out' : p.stock <= 5 ? 'low' : '';
  const stockLabel = p.stock === 0 ? 'Tükendi' : p.stock <= 5 ? `Stokta son ${p.stock} ürün` : `Stokta ${p.stock} adet`;

  main.innerHTML = `
    <div class="wrap">
      <nav class="crumbs" aria-label="Konum"><a href="#/">Ana sayfa</a> / <a href="#/kategori/${encodeURIComponent(p.category)}">${esc(p.category)}</a> / ${esc(p.name)}</nav>
      <article class="product-page">
        ${art(p)}
        <div class="product-info">
          <span class="card-cat">${esc(p.category)}</span>
          <h1>${esc(p.name)}</h1>
          ${p.description ? `<p class="desc">${esc(p.description)}</p>` : ''}
          <div class="price-row">
            <span class="price-tag price-tag-lg">${fmt(p.price)}</span>
            <span class="stock-line ${stockClass}">${stockLabel}</span>
          </div>
          <div class="buy-row">
            <div class="stepper" aria-label="Adet">
              <button data-qty="-1" aria-label="Adedi azalt">−</button>
              <output id="qty" aria-live="polite">1</output>
              <button data-qty="1" aria-label="Adedi artır">+</button>
            </div>
            <button class="btn btn-primary" id="buy-btn">Sepete ekle</button>
          </div>
          <ul class="pay-hints" aria-label="Ödeme seçenekleri">
            ${Object.values(PAYMENT).map((m) => `<li><strong>${m.name}</strong>${m.rule}</li>`).join('')}
          </ul>
        </div>
      </article>
      <section class="section" aria-labelledby="recs-title">
        <div class="section-head">
          <div>
            <h2 id="recs-title">Bununla birlikte bakılanlar</h2>
            <p>${state.ai?.enabled
              ? `Önce ${esc(PROVIDERS[state.ai.provider] ?? state.ai.provider)} tamamlayıcı ürünleri seçer ve gerekçesini yazar; kalan yerleri satış verisi doldurur.`
              : 'Her önerinin altında neden önerildiği yazar.'}</p>
          </div>
        </div>
        <ul class="product-grid" id="product-recs">
          ${Array.from({ length: 4 }, () => '<li class="skeleton" style="height:320px"></li>').join('')}
        </ul>
      </section>
    </div>`;

  const sync = () => {
    $('#qty').textContent = qty;
    $('[data-qty="-1"]').disabled = qty <= 1;
    $('[data-qty="1"]').disabled = qty >= left();
    $('#buy-btn').disabled = left() <= 0;
    $('#buy-btn').textContent = p.stock === 0 ? 'Tükendi' : left() <= 0 ? 'Stoktakilerin hepsi sepette' : 'Sepete ekle';
  };
  main.querySelectorAll('[data-qty]').forEach((b) => b.addEventListener('click', () => {
    qty = Math.max(1, Math.min(left(), qty + Number(b.dataset.qty)));
    sync();
  }));
  $('#buy-btn').addEventListener('click', () => {
    if (addToCart(p.id, qty)) { qty = 1; sync(); }
  });
  sync();

  try {
    const { products } = await api.recommendations({ productId: p.id, limit: 4, useAi: true });
    const grid = $('#product-recs');
    if (!grid || parseRoute().id !== p.id) return;   // bu arada başka sayfaya geçildi
    grid.innerHTML = products.length
      ? products.map((r) => productCard(product(r.id) ?? r, r.source, r.reason)).join('')
      : '<li class="empty">Bu ürün için henüz öneri yok.</li>';
  } catch (e) {
    $('#product-recs').innerHTML = `<li class="notice notice-error">${esc(e.message)}</li>`;
  }
}

/* =========================================================
   Siparişlerim
   ========================================================= */
async function renderOrders() {
  const c = customer();
  main.innerHTML = `
    <div class="wrap">
      <div class="page-title">
        <h1>Siparişlerim</h1>
        <p>${esc(c?.name ?? '')} hesabıyla verilen siparişler.</p>
      </div>
      <section class="section" id="orders"><div class="skeleton" style="height:220px"></div></section>
    </div>`;
  let orders;
  try {
    orders = await api.orders(state.customerId);
  } catch (e) {
    $('#orders').innerHTML = `<div class="notice notice-error"><strong>Siparişler yüklenemedi</strong>${esc(e.message)}</div>`;
    return;
  }
  if (!$('#orders')) return;
  $('#orders').innerHTML = orders.length
    ? `<ol class="order-list">${orders.map(orderCard).join('')}</ol>`
    : `<div class="empty"><h3>Henüz siparişin yok</h3><p>Sepetine ürün ekleyip ödemeyi tamamladığında siparişin burada görünür.</p><a class="btn btn-primary" href="#/">Alışverişe başla</a></div>`;
}

function orderCard(o) {
  const cancelled = o.status === 'CANCELLED';
  const reached = STEPS.findIndex((s) => s.status === o.status);
  const can = (a) => o.allowedActions.includes(a);
  const charged = o.amountCharged ?? o.totalAmount;
  const method = o.paymentMethod ? PAYMENT[o.paymentMethod].name : null;
  const moneyNote = method
    ? `${method} ile ödendi${Number(charged) !== Number(o.totalAmount) ? `, ürün toplamı ${fmt(o.totalAmount)}` : ''}`
    : cancelled ? 'Ödeme alınmadı' : 'Ödeme bekleniyor';

  const tracker = cancelled
    ? `<p class="cancel-band">İptal edildi <span>${method ? 'Ödemen iade edilecek, ürünler stoğa geri eklendi.' : 'Ürünler stoğa geri eklendi.'}</span></p>`
    : `<ol class="tracker" aria-label="Sipariş durumu">
        ${STEPS.map((s, i) => {
          // Geçilen adımlar mavi; siparişin şu an bulunduğu adım vurgulu. Son adıma ulaşan sipariş tamamen mavidir.
          const cls = i < reached || o.status === 'DELIVERED' ? 'step-reached' : i === reached ? 'step-now' : '';
          return `<li class="${cls}"${i === reached ? ' aria-current="step"' : ''}>${s.label}</li>`;
        }).join('')}
      </ol>`;

  const store = [
    can('ship') ? `<button class="btn btn-ghost btn-sm" data-order-action="ship" data-id="${o.id}">Kargoya ver</button>` : '',
    can('deliver') ? `<button class="btn btn-ghost btn-sm" data-order-action="deliver" data-id="${o.id}">Teslim edildi olarak işaretle</button>` : '',
  ].join('');

  const actions = [
    can('pay') ? `
      <div class="inline-pay">
        <label class="visually-hidden" for="pay-${o.id}">Ödeme yöntemi</label>
        <select id="pay-${o.id}">${Object.entries(PAYMENT).map(([k, m]) => `<option value="${k}">${m.name}: ${fmt(m.charge(Number(o.totalAmount)))}</option>`).join('')}</select>
        <button class="btn btn-primary btn-sm" data-order-action="pay" data-id="${o.id}">Öde</button>
      </div>` : '',
    can('cancel') ? `<button class="btn btn-danger btn-sm" data-order-action="cancel" data-id="${o.id}">Siparişi iptal et</button>` : '',
    store ? `<div class="store-actions"><span class="store-label">Mağaza tarafı (demo)</span>${store}</div>` : '',
  ].join('');

  return `
    <li class="order-card${cancelled ? ' is-cancelled' : ''}">
      <div class="order-top">
        <div>
          <h2>Sipariş #${o.id}</h2>
          <time datetime="${o.createdAt}">${dateFmt.format(new Date(o.createdAt))}</time>
        </div>
        <div class="order-money">
          <strong>${fmt(charged)}</strong>
          <span>${moneyNote}</span>
        </div>
      </div>
      ${tracker}
      <ul class="order-items">
        ${o.items.map((i) => {
          const p = product(i.productId) ?? { id: i.productId, name: i.productName, category: '' };
          return `<li class="order-item">${art(p)}<span><a href="#/urun/${i.productId}">${esc(i.productName)}</a> × ${i.quantity}</span></li>`;
        }).join('')}
      </ul>
      ${actions ? `<div class="order-actions">${actions}</div>` : ''}
    </li>`;
}

const ACTION_DONE = {
  pay: (o) => `Sipariş #${o.id} ödendi`,
  cancel: (o) => `Sipariş #${o.id} iptal edildi`,
  ship: (o) => `Sipariş #${o.id} kargoya verildi`,
  deliver: (o) => `Sipariş #${o.id} teslim edildi`,
};

async function runOrderAction(btn) {
  const { orderAction: action, id } = btn.dataset;
  if (action === 'cancel' && !btn.dataset.confirm) {
    btn.dataset.confirm = '1';
    btn.textContent = 'İptali onayla';
    return;
  }
  btn.disabled = true;
  try {
    const o = action === 'pay' ? await api.pay(id, $(`#pay-${id}`).value) : await api[action](id);
    toast(ACTION_DONE[action](o));
  } catch (e) {
    toast(e.message, 'error');
  }
  await Promise.all([loadProducts().catch(() => {}), refreshNotifications()]);
  if (parseRoute().name === 'orders') renderOrders();
}

/* =========================================================
   Sepet
   ========================================================= */
function addToCart(id, qty = 1, { silent = false } = {}) {
  const p = product(id);
  if (!p) return false;
  const current = cartQty(id);
  if (current + qty > p.stock) {
    if (!silent) toast(p.stock - current > 0 ? `Stokta yalnızca ${p.stock} adet var.` : `${p.name} için stoktaki ürünlerin hepsi sepetinde.`, 'error');
    return false;
  }
  const line = state.cart.find((l) => l.productId === p.id);
  if (line) line.qty += qty; else state.cart.push({ productId: p.id, qty });
  saveCart();
  bumpCount();
  if (!silent) toast(`${p.name} sepete eklendi`);
  refreshAddButtons();
  if (!$('#cart-drawer').hidden) renderDrawer();
  return true;
}

function setQty(id, qty) {
  const p = product(id);
  const line = state.cart.find((l) => l.productId === Number(id));
  if (!line || !p) return;
  if (qty <= 0) state.cart = state.cart.filter((l) => l !== line);
  else line.qty = Math.min(qty, p.stock);
  saveCart();
  refreshAddButtons();
  renderDrawer();
}

function renderCartCount() {
  $('#cart-count').textContent = state.cart.reduce((s, l) => s + l.qty, 0);
}
function bumpCount() {
  const el = $('#cart-count');
  el.classList.remove('bump');
  void el.offsetWidth; // animasyonu yeniden başlat
  el.classList.add('bump');
}
function refreshAddButtons() {
  document.querySelectorAll('.add-btn[data-add]').forEach((b) => {
    const p = product(b.dataset.add);
    if (p) b.outerHTML = addButton(p);
  });
}

let lastFocus = null;
function openDrawer() {
  lastFocus = document.activeElement;
  state.drawer = { ...state.drawer, mode: 'cart', error: null, result: null, busy: false };
  $('#scrim').hidden = false;
  $('#cart-drawer').hidden = false;
  document.body.style.overflow = 'hidden';
  renderDrawer();
  $('#drawer-close')?.focus();
}
function closeDrawer() {
  $('#scrim').hidden = true;
  $('#cart-drawer').hidden = true;
  document.body.style.overflow = '';
  lastFocus?.focus?.();
}

function drawerHead(title, back) {
  return `
    <div class="drawer-head">
      <div>
        ${back ? `<button class="link-btn" data-drawer="cart">Sepete dön</button>` : ''}
        <h2 id="drawer-title">${title}</h2>
      </div>
      <button class="icon-btn" id="drawer-close" aria-label="Kapat">${ICON_CLOSE}</button>
    </div>`;
}

function renderDrawer() {
  const box = $('#drawer-inner');
  const d = state.drawer;
  const total = cartTotal();

  if (d.mode === 'done' || d.mode === 'failed') {
    const o = d.result;
    box.innerHTML = `
      ${drawerHead(d.mode === 'done' ? 'Sipariş tamamlandı' : 'Ödeme alınamadı')}
      <div class="drawer-body">
        ${d.mode === 'done' ? `
          <div class="order-placed">
            <div class="done-mark">${ICON_CHECK}</div>
            <h3>Siparişin alındı</h3>
            <p>Sipariş #${o.id}: ${PAYMENT[o.paymentMethod].name} ile ${fmt(o.amountCharged)} ödendi. Durum değiştikçe zil simgesinden bildirim alırsın.</p>
          </div>` : `
          <div class="notice notice-error">
            <strong>${esc(d.error)}</strong>
            Sipariş #${o.id} oluşturuldu ve ödeme bekliyor. Siparişlerim sayfasından başka bir yöntemle ödeyebilir ya da iptal edebilirsin.
          </div>`}
      </div>
      <div class="drawer-foot">
        <a class="btn btn-primary btn-block" href="#/siparislerim" data-close-drawer>Siparişimi takip et</a>
        <button class="btn btn-ghost btn-block" data-close-drawer>Alışverişe devam et</button>
      </div>`;
    return;
  }

  if (d.mode === 'checkout') {
    const charge = PAYMENT[d.method].charge(total);
    const overLimit = d.method === 'CREDIT_CARD' && total > PAYMENT.CREDIT_CARD.limit;
    box.innerHTML = `
      ${drawerHead('Ödeme', true)}
      <div class="drawer-body">
        <div class="sum-row small"><span>${state.cart.reduce((s, l) => s + l.qty, 0)} ürün, ara toplam</span><strong>${fmt(total)}</strong></div>
        <fieldset class="pay-options">
          <legend>Ödeme yöntemi</legend>
          ${Object.entries(PAYMENT).map(([key, m]) => {
            const amount = m.charge(total);
            const diff = round2(amount - total);
            let note = '';
            if (key === 'CREDIT_CARD' && total > m.limit) note = '<small class="warn">Kart limitini aşıyor</small>';
            else if (diff > 0) note = `<small>+${fmt(diff)} hizmet bedeli</small>`;
            else if (diff < 0) note = `<small class="gain">${fmt(-diff)} indirim</small>`;
            return `
              <label class="pay-option">
                <input type="radio" name="pay" value="${key}" ${d.method === key ? 'checked' : ''}>
                <span><span class="pay-name">${m.name}</span><br><span class="pay-rule">${m.rule}</span></span>
                <span class="pay-amount">${fmt(amount)}${note}</span>
              </label>`;
          }).join('')}
        </fieldset>
        ${overLimit ? `<div class="notice"><strong>Bu tutar kart limitinin üzerinde</strong>Banka ödemeyi reddedecek. Havale ya da PayPal seçebilirsin.</div>` : ''}
        ${d.error ? `<div class="notice notice-error" role="alert"><strong>Sipariş oluşturulamadı</strong>${esc(d.error)}</div>` : ''}
        <p class="pay-rule">Teslimat: ${esc(customer()?.name ?? '')}, ${esc(customer()?.email ?? '')}</p>
      </div>
      <div class="drawer-foot">
        <div class="sum-row"><span>Ödenecek tutar</span><strong>${fmt(charge)}</strong></div>
        <button class="btn btn-primary btn-block" id="pay-btn" ${d.busy ? 'disabled' : ''}>${d.busy ? 'Ödeme işleniyor…' : `${fmt(charge)} öde`}</button>
      </div>`;
    return;
  }

  // Sepet görünümü
  box.innerHTML = `
    ${drawerHead('Sepetin')}
    <div class="drawer-body">
      ${state.cart.length ? `
        <ul class="cart-list">
          ${state.cart.map((l) => {
            const p = product(l.productId);
            return `
              <li class="cart-line">
                ${art(p)}
                <div>
                  <div class="name">${esc(p.name)}</div>
                  <div class="unit">${fmt(p.price)} / adet</div>
                  <div class="stepper stepper-sm" aria-label="${esc(p.name)} adedi">
                    <button data-set-qty="${p.id}" data-to="${l.qty - 1}" aria-label="Azalt">−</button>
                    <output>${l.qty}</output>
                    <button data-set-qty="${p.id}" data-to="${l.qty + 1}" aria-label="Artır" ${l.qty >= p.stock ? 'disabled' : ''}>+</button>
                  </div>
                </div>
                <div class="line-right">
                  <span class="line-total">${fmt(p.price * l.qty)}</span>
                  <button class="remove-btn" data-set-qty="${p.id}" data-to="0">Kaldır</button>
                </div>
              </li>`;
          }).join('')}
        </ul>
        <div class="mini-recs" id="mini-recs"></div>` : `
        <div class="empty">
          <h3>Sepetin boş</h3>
          <p>Beğendiğin ürünün yanındaki + düğmesine bas, buraya gelsin.</p>
          <button class="btn btn-ghost" data-close-drawer data-go="#/">Ürünlere göz at</button>
        </div>`}
    </div>
    ${state.cart.length ? `
      <div class="drawer-foot">
        <div class="sum-row"><span>Ara toplam</span><strong>${fmt(total)}</strong></div>
        <button class="btn btn-primary btn-block" data-drawer="checkout">Ödemeye geç</button>
      </div>` : ''}`;
  if (state.cart.length) loadMiniRecs();
}

async function loadMiniRecs() {
  const last = state.cart[state.cart.length - 1];
  const inCart = new Set(state.cart.map((l) => l.productId));
  try {
    const { products } = await api.recommendations({ productId: last.productId, limit: 6 });
    const recs = products.filter((r) => !inCart.has(r.id)).slice(0, 3);
    const box = $('#mini-recs');
    if (!box || !recs.length) return;
    box.innerHTML = `
      <h3>${esc(product(last.productId).name)} ile birlikte</h3>
      <ul>
        ${recs.map((r) => {
          const p = product(r.id) ?? r;
          return `
            <li class="mini-rec">
              ${art(p)}
              <div><div class="name">${esc(p.name)}</div><span class="price">${fmt(p.price)}</span> ${reasonChip(r.source)}</div>
              ${addButton(p)}
            </li>`;
        }).join('')}
      </ul>`;
  } catch { /* öneri gelmezse sepet yine çalışır */ }
}

async function checkout() {
  const d = state.drawer;
  d.busy = true;
  d.error = null;
  renderDrawer();
  let order;
  try {
    order = await api.createOrder(state.customerId, state.cart.map((l) => ({ productId: l.productId, quantity: l.qty })));
  } catch (e) {
    d.busy = false;
    d.error = e.message;
    await loadProducts().catch(() => {});
    renderDrawer();
    return;
  }
  // Sipariş oluştu, stok ayrıldı: sepet boşaltılır. Ödeme başarısız olsa da sipariş "ödeme bekliyor" olarak kalır.
  state.cart = [];
  saveCart();
  try {
    d.result = await api.pay(order.id, d.method);
    d.mode = 'done';
  } catch (e) {
    d.result = order;
    d.error = e.message;
    d.mode = 'failed';
  }
  d.busy = false;
  renderDrawer();
  await Promise.all([loadProducts().catch(() => {}), refreshNotifications()]);
  refreshAddButtons();
}

/* =========================================================
   Bildirimler (Observer deseninin müşteriye görünen yüzü)
   ========================================================= */
const seenKey = () => `ac.seen.${state.customerId}`;

async function refreshNotifications() {
  const c = customer();
  if (!c) return;
  try {
    state.notifications = await api.notifications(c.email);
  } catch { return; }
  const seen = Number(localStorage.getItem(seenKey())) || 0;
  const unread = state.notifications.filter((n) => n.id > seen).length;
  const badge = $('#bell-badge');
  badge.hidden = unread === 0;
  badge.textContent = unread > 9 ? '9+' : unread;
  $('#bell-btn').setAttribute('aria-label', unread ? `Bildirimler, ${unread} okunmamış` : 'Bildirimler');
  if (!$('#bell-panel').hidden) renderBell(seen);
}

function renderBell(seen) {
  $('#bell-list').innerHTML = state.notifications.length
    ? state.notifications.map((n) => `
        <li class="${n.id > seen ? 'unread' : ''}">${esc(n.message)}<time datetime="${n.sentAt}">${dateFmt.format(new Date(n.sentAt))}</time></li>`).join('')
    : '<li>Henüz bildirim yok.</li>';
}

function toggleBell(force) {
  const panel = $('#bell-panel');
  const open = force ?? panel.hidden;
  panel.hidden = !open;
  $('#bell-btn').setAttribute('aria-expanded', String(open));
  if (open) {
    const seen = Number(localStorage.getItem(seenKey())) || 0;
    renderBell(seen);
    const max = Math.max(0, ...state.notifications.map((n) => n.id));
    localStorage.setItem(seenKey(), String(max));
    $('#bell-badge').hidden = true;
  }
}

/* =========================================================
   Bildirim balonu
   ========================================================= */
function toast(message, kind = '') {
  const el = document.createElement('div');
  el.className = `toast ${kind}`;
  el.textContent = message;
  $('#toasts').append(el);
  setTimeout(() => el.remove(), kind === 'error' ? 4500 : 2600);
}

/* =========================================================
   Müşteri seçimi
   ========================================================= */
function renderAccount() {
  const select = $('#customer-select');
  select.innerHTML = state.customers.map((c) => `<option value="${c.id}">${esc(c.name)}</option>`).join('');
  select.value = state.customerId;
  const c = customer();
  $('#account-avatar').textContent = c ? c.name.split(' ').map((w) => w[0]).join('').slice(0, 2) : '';
}

/* =========================================================
   Olaylar
   ========================================================= */
document.addEventListener('click', (e) => {
  const t = e.target.closest('button, a');
  if (!t) {
    if (!e.target.closest('.bell-wrap')) toggleBell(false);
    return;
  }
  if (!t.closest('.bell-wrap')) toggleBell(false);

  if (t.dataset.add) return addToCart(t.dataset.add);
  if (t.dataset.addBundle) {
    const ids = t.dataset.addBundle.split(',').map(Number);
    const added = ids.filter((id) => addToCart(id, 1, { silent: true }));
    toast(added.length ? `${added.length} ürün sepete eklendi` : 'Bu ürünlerin hepsi zaten stok sınırında', added.length ? '' : 'error');
    return;
  }
  if (t.dataset.anchor) return loadVitrine(Number(t.dataset.anchor));
  if (t.dataset.example) {
    $('#assistant-input').value = t.dataset.example;
    return runAssistant(t.dataset.example);
  }
  if ('assistantClear' in t.dataset) {
    state.assistant = { query: '', busy: false, result: null, error: null };
    $('#assistant-input').value = '';
    paintAssistant();
    $('#assistant-input').focus();
    return;
  }
  if (t.dataset.orderAction) return runOrderAction(t);
  if (t.dataset.setQty) return setQty(Number(t.dataset.setQty), Number(t.dataset.to));
  if (t.dataset.drawer) {
    state.drawer.mode = t.dataset.drawer;
    state.drawer.error = null;
    renderDrawer();
    $('#drawer-close')?.focus();
    return;
  }
  if (t.id === 'pay-btn') return checkout();
  if (t.id === 'drawer-close' || 'closeDrawer' in t.dataset) {
    closeDrawer();
    if (t.dataset.go) location.hash = t.dataset.go;
    return;
  }
  if (t.id === 'cart-btn') return openDrawer();
  if (t.id === 'bell-btn') return toggleBell();
  if ('clearSearch' in t.dataset) {
    state.query = '';
    $('#search-input').value = '';
    render();
  }
});

document.addEventListener('change', (e) => {
  if (e.target.id === 'sort') {
    state.sort = e.target.value;
    renderCatalog(parseRoute().category);
  }
  if (e.target.name === 'pay') {
    state.drawer.method = e.target.value;
    renderDrawer();
    document.querySelector(`input[name="pay"][value="${state.drawer.method}"]`)?.focus();
  }
  if (e.target.id === 'customer-select') {
    state.customerId = Number(e.target.value);
    localStorage.setItem('ac.customer', state.customerId);
    renderAccount();
    refreshNotifications();
    toast(`${customer().name} olarak alışveriş yapıyorsun`);
    if (parseRoute().name === 'orders') renderOrders();
  }
});

$('#scrim').addEventListener('click', closeDrawer);

document.addEventListener('submit', (e) => {
  if (e.target.id !== 'assistant-form') return;
  e.preventDefault();
  runAssistant($('#assistant-input').value);
});

document.addEventListener('keydown', (e) => {
  if (e.key !== 'Escape') return;
  if (!$('#cart-drawer').hidden) closeDrawer();
  else toggleBell(false);
});

let searchTimer;
$('#search-input').addEventListener('input', (e) => {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(() => {
    state.query = e.target.value;
    const route = parseRoute();
    if (route.name !== 'home') location.hash = '#/';
    else render();
  }, 200);
});
$('#search-form').addEventListener('submit', (e) => {
  e.preventDefault();
  state.query = $('#search-input').value;
  if (parseRoute().name !== 'home') location.hash = '#/';
  else render();
  $('#katalog')?.scrollIntoView({ behavior: 'smooth' });
});

window.addEventListener('hashchange', () => {
  render();
  window.scrollTo(0, 0);
  main.focus({ preventScroll: true });
});

/* =========================================================
   Başlat
   ========================================================= */
async function start() {
  main.innerHTML = '<p class="loading">Mağaza yükleniyor…</p>';
  try {
    const [customers] = await Promise.all([api.customers(), loadProducts()]);
    state.customers = customers;
  } catch (e) {
    main.innerHTML = `
      <div class="wrap section">
        <div class="empty">
          <h3>Mağazaya bağlanılamadı</h3>
          <p>${esc(e.message)}</p>
          <p>Önce ecommerce-service, sonra gateway uygulamasını başlatıp sayfayı yenileyin.</p>
          <button class="btn btn-primary" onclick="location.reload()">Sayfayı yenile</button>
        </div>
      </div>`;
    return;
  }
  if (!customer()) state.customerId = state.customers[0]?.id ?? null;
  renderAccount();
  renderCartCount();
  render();
  refreshNotifications();
  refreshAiStatus();
}

start();
