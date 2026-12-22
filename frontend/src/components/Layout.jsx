import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { ThemeSwitch } from '../theme.jsx';
import {
  LayoutDashboard, ShoppingCart, FileText, Undo2, BookOpen, Tags, Truck, PackagePlus,
  BarChart3, ClipboardList, Users as UsersIcon, Settings as SettingsIcon,
} from 'lucide-react';

const Item = ({ to, end, icon: Icon, children }) => (
  <NavLink to={to} end={end} className={({ isActive }) => (isActive ? 'on' : '')}>
    {Icon && <Icon size={17} strokeWidth={1.9} />}
    <span>{children}</span>
  </NavLink>
);

export default function Layout() {
  const { user, logout, hasRole } = useAuth();
  const nav = useNavigate();
  const mgr = hasRole('ADMIN', 'MANAGER');
  const [open, setOpen] = useState(false);
  const menuRef = useRef(null);

  // bấm ra ngoài thì đóng menu
  useEffect(() => {
    const close = (e) => { if (menuRef.current && !menuRef.current.contains(e.target)) setOpen(false); };
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  // mỗi 60 giây báo cho backend biết người dùng vẫn đang mở trang (để thống kê "đang hoạt động")
  useEffect(() => {
    const ping = () => api('/auth/ping', { method: 'POST' }).catch(() => {});
    ping();
    const t = setInterval(ping, 60000);
    return () => clearInterval(t);
  }, []);

  const doLogout = async () => { await logout(); nav('/login'); };
  return (
    <div className="shell">
      <aside className="side">
        <div className="brand">Thư quán Victory<small>Trung tâm NN - TH Victory</small></div>
        {mgr && <Item to="/" end icon={LayoutDashboard}>Tổng quan</Item>}
        <div className="grp">Bán hàng</div>
        <Item to="/pos" icon={ShoppingCart}>Bán hàng</Item>
        {mgr && (
          <>
            <Item to="/invoices" icon={FileText}>Hóa đơn</Item>
            <Item to="/returns" icon={Undo2}>Trả sách</Item>
          </>
        )}
        {mgr && (
          <>
            <div className="grp">Kho &amp; danh mục</div>
            <Item to="/books" icon={BookOpen}>Danh mục sách</Item>
            <Item to="/categories" icon={Tags}>Thể loại sách</Item>
            <Item to="/suppliers" icon={Truck}>Nhà cung cấp</Item>
            <Item to="/receipts" icon={PackagePlus}>Nhập kho</Item>
            <div className="grp">Báo cáo</div>
            <Item to="/stats" icon={BarChart3}>Thống kê doanh thu</Item>
            <Item to="/reports" icon={ClipboardList}>Báo cáo chi tiết</Item>
          </>
        )}
        {hasRole('ADMIN') && (
          <>
            <div className="grp">Hệ thống</div>
            <Item to="/admin/users" icon={UsersIcon}>Tài khoản</Item>
            <Item to="/admin/settings" icon={SettingsIcon}>Cấu hình</Item>
          </>
        )}
      </aside>
      <div className="main">
        <div className="top">
          <div className="muted">Hệ thống quản lý thư quán</div>
          <div className="who">
            <ThemeSwitch />
            <span style={{ marginLeft: 6 }}>Xin chào,</span>
            {hasRole('ADMIN') ? (
              <span className="user-menu" ref={menuRef}>
                <button type="button" className="user-menu-btn" aria-expanded={open} onClick={() => setOpen(!open)}>
                  {user.fullName} ▾
                </button>
                {open && (
                  <div className="user-menu-list">
                    <Link to="/admin/activity" onClick={() => setOpen(false)}>Nhật ký hoạt động</Link>
                    <Link to="/admin/traffic" onClick={() => setOpen(false)}>Lưu lượng truy cập</Link>
                  </div>
                )}
              </span>
            ) : (
              <b>{user.fullName}</b>
            )}
            <button className="btn sm" style={{ marginLeft: 10 }} onClick={doLogout}>Đăng xuất</button>
          </div>
        </div>
        <div className="content"><Outlet /></div>
      </div>
    </div>
  );
}
