import { useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { BookOpen, KeyRound } from "lucide-react";
import { useAuth } from "../auth.jsx";
import { ThemeSwitch } from "../theme.jsx";

export default function Login() {
  const { user, login } = useAuth();
  const navigate = useNavigate();

  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [err, setErr] = useState("");
  const [busy, setBusy] = useState(false);

  // Nếu đã đăng nhập thì tự động chuyển về trang chủ
  if (user) return <Navigate to="/" replace />;

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setErr("");
    try {
      await login(username, password);
      navigate("/", { replace: true });
    } catch (cause) {
      setErr(cause.message || "Đăng nhập thất bại");
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-screen">
      <section className="auth-aside">
        <div className="auth-brand">
          <span className="brand-mark">
            <BookOpen size={23} />
          </span>
          <span>
            <strong>VICTORY</strong>
            <small>THƯ QUÁN</small>
          </span>
        </div>
        <div className="auth-aside-copy">
          <span className="eyebrow">TRUNG TÂM NN-TH VICTORY</span>
          <h1>Quản lý thư quán, gọn trong một nơi.</h1>
          <p>Sách, tồn kho, bán hàng và báo cáo vận hành.</p>
        </div>
        <div className="auth-aside-foot">
          <span className="auth-orbit">
            <BookOpen size={58} strokeWidth={1} />
          </span>
          <span>VICTORY · READING SHOP</span>
        </div>
      </section>

      <section className="auth-main">
        <div className="auth-theme"><ThemeSwitch /></div>
        <form className="auth-card" onSubmit={submit}>
          <span className="auth-card-icon">
            <KeyRound size={20} />
          </span>
          <span className="eyebrow">KHU VỰC NHÂN VIÊN</span>
          <h2>Đăng nhập</h2>
          <p className="auth-subtitle">
            Đăng nhập bằng tài khoản do quản trị viên cấp.
          </p>

          <div className="auth-fields">
            <label>
              Tên đăng nhập
              <input
                name="username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
                autoComplete="username"
                autoFocus
              />
            </label>
            <label>
              Mật khẩu
              <input
                name="password"
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                autoComplete="current-password"
              />
            </label>
          </div>

          {err && (
            <div className="alert alert-error" role="alert">
              {err}
            </div>
          )}

          <button className="button button-primary auth-submit" disabled={busy}>
            {busy ? "Đang xử lý..." : "Đăng nhập"}
          </button>

          <span className="auth-footer">
            Thư quán Victory · Hệ thống nội bộ
          </span>
        </form>
      </section>
    </main>
  );
}
