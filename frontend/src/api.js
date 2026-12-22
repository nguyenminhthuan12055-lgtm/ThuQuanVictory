// Lớp gọi API backend: tự gắn JWT, tự xử lý hết phiên đăng nhập.
const TOKEN = 'tq_token';
const USER = 'tq_user';

export const getToken = () => localStorage.getItem(TOKEN);
export const saveSession = (token, user) => {
  localStorage.setItem(TOKEN, token);
  localStorage.setItem(USER, JSON.stringify(user));
};
export const clearSession = () => {
  localStorage.removeItem(TOKEN);
  localStorage.removeItem(USER);
};
export const savedUser = () => {
  try { return JSON.parse(localStorage.getItem(USER)); } catch { return null; }
};

export async function api(path, { method = 'GET', body, raw = false } = {}) {
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const t = getToken();
  if (t) headers.Authorization = 'Bearer ' + t;
  const res = await fetch('/api' + path, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined });
  if (res.status === 401 && !path.startsWith('/auth/login')) {
    clearSession();
    window.location.href = '/login';
    throw new Error('Phiên đăng nhập đã hết hạn');
  }
  if (raw) {
    if (!res.ok) throw new Error('Có lỗi xảy ra, vui lòng thử lại');
    return res;
  }
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { data = null; }
  if (!res.ok) {
    throw new Error((data && data.message) || (res.status === 403 ? 'Bạn không có quyền thực hiện chức năng này' : 'Có lỗi xảy ra, vui lòng thử lại'));
  }
  return data;
}

export async function download(path, filename) {
  const res = await api(path, { raw: true });
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url; a.download = filename;
  document.body.appendChild(a); a.click(); a.remove();
  URL.revokeObjectURL(url);
}
