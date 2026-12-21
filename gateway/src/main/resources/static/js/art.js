// Ürün çizimleri. Her ürün adındaki anahtar kelimeye göre bir SVG seçilir;
// yeni eklenen ve eşleşmeyen ürünler için genel bir kutu çizimi kullanılır.

const INK = '#14213D';
const COBALT = '#2747D9';
const SAFFRON = '#FFC233';
const MINT = '#12936A';
const CORAL = '#D93F3F';
const WHITE = '#FFFFFF';

const S = `stroke="${INK}" stroke-width="4" stroke-linejoin="round" stroke-linecap="round"`;

const drawings = {
  laptop: () => `
    <rect x="45" y="28" width="110" height="74" rx="6" fill="${WHITE}" ${S}/>
    <rect x="53" y="36" width="94" height="58" rx="2" fill="${COBALT}"/>
    <path d="M63 50h28M63 61h48M63 72h20M91 72h18" stroke="${SAFFRON}" stroke-width="4" stroke-linecap="round"/>
    <path d="M28 102h144l-10 16H38z" fill="${WHITE}" ${S}/>
    <path d="M88 109h24" ${S}/>`,

  phone: () => `
    <rect x="72" y="14" width="56" height="118" rx="12" fill="${WHITE}" ${S}/>
    <rect x="79" y="24" width="42" height="98" rx="5" fill="${COBALT}"/>
    <rect x="92" y="18" width="16" height="3" rx="1.5" fill="${INK}"/>
    <rect x="86" y="34" width="12" height="12" rx="3" fill="${SAFFRON}"/>
    <rect x="102" y="34" width="12" height="12" rx="3" fill="${WHITE}"/>
    <rect x="86" y="50" width="12" height="12" rx="3" fill="${WHITE}"/>
    <rect x="102" y="50" width="12" height="12" rx="3" fill="${SAFFRON}"/>`,

  phoneCase: () => `
    <rect x="68" y="14" width="64" height="120" rx="16" fill="${SAFFRON}" ${S}/>
    <rect x="78" y="25" width="26" height="30" rx="8" fill="${WHITE}" ${S}/>
    <circle cx="91" cy="33" r="4" fill="${INK}"/>
    <circle cx="91" cy="47" r="4" fill="${INK}"/>
    <path d="M100 96a10 10 0 1 1 0 .1" fill="none" stroke="${INK}" stroke-width="3"/>`,

  tablet: () => `
    <rect x="34" y="20" width="124" height="104" rx="12" fill="${WHITE}" ${S}/>
    <rect x="44" y="30" width="104" height="84" rx="4" fill="${COBALT}"/>
    <path d="M58 48h50M58 60h70M58 72h40" stroke="${WHITE}" stroke-width="4" stroke-linecap="round" opacity=".85"/>
    <path d="M150 128l26-74 8 3-26 74-9 4z" fill="${SAFFRON}" ${S}/>`,

  watch: () => `
    <rect x="84" y="8" width="32" height="134" rx="9" fill="${COBALT}" ${S}/>
    <rect x="68" y="44" width="64" height="62" rx="18" fill="${WHITE}" ${S}/>
    <path d="M100 75V60M100 75l11 8" ${S}/>
    <circle cx="100" cy="75" r="3" fill="${INK}"/>
    <rect x="132" y="66" width="6" height="16" rx="3" fill="${SAFFRON}" ${S}/>`,

  headphones: () => `
    <path d="M52 96V76a48 48 0 0 1 96 0v20" fill="none" stroke="${INK}" stroke-width="9" stroke-linecap="round"/>
    <rect x="38" y="84" width="30" height="44" rx="12" fill="${SAFFRON}" ${S}/>
    <rect x="132" y="84" width="30" height="44" rx="12" fill="${SAFFRON}" ${S}/>
    <path d="M60 92v28M140 92v28" stroke="${INK}" stroke-width="3" stroke-linecap="round" opacity=".35"/>`,

  mouse: () => `
    <rect x="70" y="22" width="60" height="102" rx="30" fill="${WHITE}" ${S}/>
    <path d="M100 22v38M70 60h60" ${S}/>
    <rect x="95" y="34" width="10" height="16" rx="5" fill="${COBALT}" ${S}/>`,

  keyboard: () => {
    let keys = '';
    for (let r = 0; r < 3; r++) {
      for (let k = 0; k < 9; k++) {
        const fill = r === 1 && k === 6 ? SAFFRON : WHITE;
        keys += `<rect x="${36 + k * 14.2}" y="${56 + r * 14}" width="10" height="10" rx="2" fill="${fill}" stroke="${INK}" stroke-width="2"/>`;
      }
    }
    return `
      <rect x="24" y="46" width="152" height="70" rx="9" fill="${COBALT}" ${S}/>
      ${keys}
      <rect x="62" y="99" width="76" height="9" rx="2" fill="${WHITE}" stroke="${INK}" stroke-width="2"/>`;
  },

  monitor: () => `
    <rect x="26" y="16" width="148" height="92" rx="7" fill="${WHITE}" ${S}/>
    <rect x="35" y="25" width="130" height="74" rx="2" fill="${COBALT}"/>
    <rect x="44" y="34" width="54" height="56" rx="3" fill="${WHITE}" opacity=".9"/>
    <rect x="104" y="34" width="52" height="25" rx="3" fill="${SAFFRON}"/>
    <rect x="104" y="65" width="52" height="25" rx="3" fill="${WHITE}" opacity=".5"/>
    <path d="M90 108h20l6 18H84z" fill="${WHITE}" ${S}/>
    <path d="M70 128h60" ${S}/>`,

  webcam: () => `
    <circle cx="100" cy="62" r="40" fill="${WHITE}" ${S}/>
    <circle cx="100" cy="62" r="22" fill="${COBALT}" ${S}/>
    <circle cx="100" cy="62" r="7" fill="${SAFFRON}"/>
    <circle cx="128" cy="36" r="4" fill="${MINT}"/>
    <path d="M86 102l-8 22h44l-8-22" fill="${WHITE}" ${S}/>`,

  bag: () => `
    <path d="M80 46V33a9 9 0 0 1 9-9h22a9 9 0 0 1 9 9v13" fill="none" ${S}/>
    <rect x="30" y="46" width="140" height="84" rx="12" fill="${COBALT}" ${S}/>
    <rect x="56" y="78" width="88" height="34" rx="7" fill="${WHITE}" ${S}/>
    <path d="M66 90h68" stroke="${SAFFRON}" stroke-width="4" stroke-linecap="round"/>`,

  hub: () => `
    <path d="M56 76H28" ${S}/>
    <rect x="12" y="68" width="18" height="16" rx="3" fill="${SAFFRON}" ${S}/>
    <rect x="56" y="48" width="106" height="56" rx="14" fill="${WHITE}" ${S}/>
    <rect x="72" y="64" width="16" height="9" rx="2" fill="${INK}"/>
    <rect x="94" y="64" width="16" height="9" rx="2" fill="${INK}"/>
    <rect x="116" y="64" width="16" height="9" rx="2" fill="${INK}"/>
    <rect x="72" y="80" width="24" height="10" rx="3" fill="${COBALT}"/>
    <rect x="102" y="80" width="30" height="5" rx="2" fill="${INK}"/>
    <circle cx="148" cy="62" r="3" fill="${MINT}"/>`,

  powerbank: () => `
    <rect x="56" y="18" width="88" height="114" rx="14" fill="${SAFFRON}" ${S}/>
    <path d="M104 42l-18 30h16l-6 26 20-34h-16l6-22z" fill="${COBALT}" ${S}/>
    <circle cx="82" cy="118" r="3.5" fill="${INK}"/>
    <circle cx="94" cy="118" r="3.5" fill="${INK}"/>
    <circle cx="106" cy="118" r="3.5" fill="${INK}"/>
    <circle cx="118" cy="118" r="3.5" fill="${WHITE}" stroke="${INK}" stroke-width="2"/>`,

  mousepad: () => `
    <path d="M18 62l150-14 18 58-150 16z" fill="${COBALT}" ${S}/>
    <path d="M44 106l120-12" stroke="${WHITE}" stroke-width="3" stroke-linecap="round" opacity=".4"/>
    <rect x="118" y="62" width="26" height="38" rx="13" fill="${WHITE}" ${S} transform="rotate(-8 131 81)"/>`,

  book: (product) => {
    const covers = [COBALT, SAFFRON, MINT, CORAL];
    const cover = covers[(product.id ?? 0) % covers.length];
    const ink = cover === SAFFRON ? INK : WHITE;
    return `
      <rect x="66" y="16" width="82" height="118" rx="5" fill="${WHITE}" ${S}/>
      <rect x="58" y="12" width="82" height="118" rx="5" fill="${cover}" ${S}/>
      <path d="M70 12v118" stroke="${INK}" stroke-width="3" opacity=".3"/>
      <path d="M82 40h42M82 52h30" stroke="${ink}" stroke-width="5" stroke-linecap="round"/>
      <rect x="82" y="98" width="20" height="6" rx="3" fill="${ink}" opacity=".7"/>`;
  },

  box: () => `
    <path d="M100 22l58 26v58l-58 26-58-26V48z" fill="${WHITE}" ${S}/>
    <path d="M42 48l58 26 58-26M100 74v58" ${S}/>
    <path d="M70 35l58 26v18" stroke="${SAFFRON}" stroke-width="8" stroke-linecap="round" fill="none"/>`,
};

// Sıra önemli: "Laptop Çantası" laptop değil çanta, "Telefon Kılıfı" telefon değil kılıf.
const rules = [
  [/kılıf/i, 'phoneCase'],
  [/çanta/i, 'bag'],
  [/powerbank/i, 'powerbank'],
  [/mousepad/i, 'mousepad'],
  [/mouse/i, 'mouse'],
  [/klavye/i, 'keyboard'],
  [/monitör|monitor/i, 'monitor'],
  [/kamera/i, 'webcam'],
  [/hub/i, 'hub'],
  [/kulaklık/i, 'headphones'],
  [/saat/i, 'watch'],
  [/tablet/i, 'tablet'],
  [/telefon/i, 'phone'],
  [/dizüstü|laptop|bilgisayar/i, 'laptop'],
];

export function productArt(product) {
  let key = 'box';
  if (product.category === 'Kitap') {
    key = 'book';
  } else {
    for (const [re, k] of rules) {
      if (re.test(product.name)) { key = k; break; }
    }
  }
  return `<svg viewBox="0 0 200 150" role="img" aria-label="${escapeAttr(product.name)}" xmlns="http://www.w3.org/2000/svg">${drawings[key](product)}</svg>`;
}

/** Kategoriye göre çizimin arkasındaki zemin rengi (CSS sınıfı). */
export function tintClass(category) {
  return { Elektronik: 'tint-cobalt', Aksesuar: 'tint-saffron', Kitap: 'tint-mint' }[category] ?? 'tint-plain';
}

function escapeAttr(s) {
  return String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
