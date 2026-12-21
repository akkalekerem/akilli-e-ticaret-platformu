// Arka uçla konuşan tek yer. Tüm istekler aynı adrese (API Gateway) gider;
// gateway bunları ecommerce-service'e yönlendirir.

// Gateway, veri değiştiren isteklerde bu anahtarı ister. Bu bir demo anahtarıdır;
// gerçek bir sistemde kullanıcı giriş yapar ve tarayıcı bir oturum belirteci (JWT) gönderir.
const API_KEY = 'demo-key-123';

async function request(method, path, body) {
  const headers = { Accept: 'application/json' };
  if (method !== 'GET') headers['X-API-KEY'] = API_KEY;
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  let res;
  try {
    res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch {
    throw new ApiError('Sunucuya ulaşılamadı. Uygulamaların çalıştığını kontrol edin.', 0);
  }
  if (!res.ok) {
    let detail = `İstek başarısız oldu (${res.status}).`;
    try {
      const problem = await res.json();
      if (problem.detail) detail = problem.detail;
    } catch { /* gövde JSON değil */ }
    if (res.status === 401) detail = 'API anahtarı geçersiz.';
    if (res.status === 503 || res.status === 502) detail = 'Mağaza servisi şu an yanıt vermiyor. ecommerce-service çalışıyor mu?';
    throw new ApiError(detail, res.status);
  }
  return res.status === 204 ? null : res.json();
}

export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;
  }
}

export const api = {
  customers: () => request('GET', '/api/customers'),
  products: () => request('GET', '/api/products'),
  product: (id) => request('GET', `/api/products/${id}`),
  recommendations: ({ productId, type, limit = 4, useAi = false } = {}) => {
    const q = new URLSearchParams({ limit });
    if (productId) q.set('productId', productId);
    if (type) q.set('type', type);
    if (useAi) q.set('useAi', 'true');
    return request('GET', `/api/recommendations?${q}`);
  },
  orders: (customerId) => request('GET', `/api/orders?customerId=${customerId}`),
  createOrder: (customerId, items) => request('POST', '/api/orders', { customerId, items }),
  pay: (orderId, method) => request('POST', `/api/orders/${orderId}/pay`, { method }),
  ship: (orderId) => request('POST', `/api/orders/${orderId}/ship`),
  deliver: (orderId) => request('POST', `/api/orders/${orderId}/deliver`),
  cancel: (orderId) => request('POST', `/api/orders/${orderId}/cancel`),
  assistantStatus: () => request('GET', '/api/assistant/status'),
  smartSearch: (query) => request('POST', '/api/assistant/search', { query }),
  notifications: (recipient) => request('GET', `/api/notifications?recipient=${encodeURIComponent(recipient)}`),
};
