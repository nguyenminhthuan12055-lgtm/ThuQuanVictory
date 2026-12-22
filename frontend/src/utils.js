export const money = (n) => Number(n || 0).toLocaleString('vi-VN');

// '2026-09-23' -> '23/09/2026'
export const fmtDate = (d) => {
  if (!d) return '';
  const [y, m, day] = String(d).slice(0, 10).split('-');
  return `${day}/${m}/${y}`;
};

export const todayISO = () => {
  const d = new Date();
  const p = (x) => String(x).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
};
export const monthStartISO = () => todayISO().slice(0, 8) + '01';

export const ROLE_LABEL = { ADMIN: 'Quản trị viên', MANAGER: 'Quản lý / Thủ kho', STAFF: 'Nhân viên bán hàng' };

export const debounce = (fn, ms) => {
  let t;
  return (...a) => { clearTimeout(t); t = setTimeout(() => fn(...a), ms); };
};

// '2026-11-22T14:05:09.123' -> '22/11/2026 14:05:09' (giờ đã là giờ Việt Nam từ backend, không đổi múi giờ)
export const fmtDateTime = (s) => {
  if (!s) return '';
  const [d, t] = String(s).split('T');
  const [y, m, day] = d.split('-');
  return `${day}/${m}/${y} ${(t || '').slice(0, 8)}`;
};

// Ngày cách hôm nay n ngày, dạng YYYY-MM-DD
export const daysAgoISO = (n) => {
  const d = new Date();
  d.setDate(d.getDate() - n);
  const p = (x) => String(x).padStart(2, '0');
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`;
};

// Số tiền / số lượng rút gọn cho biểu đồ: 1.250.000 -> "1,3 tr"
export const shortNum = (v) => {
  const n = Number(v) || 0;
  if (n >= 1e9) return (n / 1e9).toFixed(1).replace('.', ',') + ' tỷ';
  if (n >= 1e6) return (n / 1e6).toFixed(1).replace('.', ',') + ' tr';
  if (n >= 1e4) return Math.round(n / 1e3) + 'k';
  return String(n);
};

// So sánh hai giá trị thật: hiện chênh lệch tuyệt đối; chỉ hiện % khi kỳ trước lớn hơn 0 (không bịa % khi chia cho 0)
export const diff = (cur, prev, unit) => {
  cur = Number(cur) || 0; prev = Number(prev) || 0;
  const d = cur - prev;
  if (d === 0) return { text: 'không đổi', cls: '' };
  const abs = Math.abs(d).toLocaleString('vi-VN') + ' ' + unit;
  const pct = prev > 0 ? ` (${(Math.abs(d) / prev * 100).toFixed(1).replace('.', ',')}%)` : '';
  return d > 0 ? { text: `▲ +${abs}${pct}`, cls: 'up' } : { text: `▼ -${abs}${pct}`, cls: 'down' };
};
