import { createContext, useContext, useEffect, useLayoutEffect, useMemo, useState, useCallback } from 'react';
import { useLocation } from 'react-router-dom';

const KEY = 'tqv-theme';
const ThemeCtx = createContext({ theme: 'dark', setTheme: () => {}, toggle: () => {} });

// Lần đầu vào web: mặc định chế độ tối (giống mẫu). Sau đó nhớ lựa chọn của người dùng.
const readSaved = () => {
  try { const v = localStorage.getItem(KEY); return v === 'light' || v === 'dark' ? v : 'dark'; } catch { return 'dark'; }
};

export function ThemeProvider({ children }) {
  const [theme, setThemeState] = useState(readSaved);
  const { pathname } = useLocation();
  // Trang in hóa đơn / báo cáo luôn dùng nền sáng để in cho đúng
  const applied = pathname.startsWith('/print/') ? 'light' : theme;

  useLayoutEffect(() => {
    document.documentElement.dataset.theme = applied;
    document.documentElement.style.colorScheme = applied;
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute('content', applied === 'dark' ? '#0b0b0e' : '#f6f6f9');
  }, [applied]);

  useEffect(() => { try { localStorage.setItem(KEY, theme); } catch { /* bỏ qua */ } }, [theme]);

  const setTheme = useCallback((t) => setThemeState(t === 'light' ? 'light' : 'dark'), []);
  const toggle = useCallback(() => setThemeState((t) => (t === 'dark' ? 'light' : 'dark')), []);
  const value = useMemo(() => ({ theme, setTheme, toggle }), [theme, setTheme, toggle]);
  return <ThemeCtx.Provider value={value}>{children}</ThemeCtx.Provider>;
}

export const useTheme = () => useContext(ThemeCtx);

/** Thanh gạt sáng / tối */
export function ThemeSwitch() {
  const { theme, toggle } = useTheme();
  const dark = theme === 'dark';
  return (
    <button type="button" className="theme-switch" role="switch" aria-checked={dark}
      aria-label={dark ? 'Đang ở chế độ tối, bấm để chuyển sang sáng' : 'Đang ở chế độ sáng, bấm để chuyển sang tối'}
      title={dark ? 'Chế độ tối' : 'Chế độ sáng'} onClick={toggle}>
      <svg className="ts-ico ts-sun" viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>
      <svg className="ts-ico ts-moon" viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z"/></svg>
      <span className="ts-knob" />
    </button>
  );
}
