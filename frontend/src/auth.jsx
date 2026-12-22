import { createContext, useContext, useState } from 'react';
import { api, clearSession, saveSession, savedUser, getToken } from './api.js';

const Ctx = createContext(null);
export const useAuth = () => useContext(Ctx);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(getToken() ? savedUser() : null);

  const login = async (username, password) => {
    const data = await api('/auth/login', { method: 'POST', body: { username, password } });
    saveSession(data.token, data.user);
    setUser(data.user);
  };
  const logout = async () => {
    try { await api('/auth/logout', { method: 'POST' }); } catch { /* vẫn đăng xuất dù không báo được backend */ }
    clearSession(); setUser(null);
  };
  const hasRole = (...roles) => !!user && roles.includes(user.role);

  return <Ctx.Provider value={{ user, login, logout, hasRole }}>{children}</Ctx.Provider>;
}
