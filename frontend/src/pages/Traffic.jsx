import { useEffect, useState } from "react";
import { api } from "../api.js";
import { ROLE_LABEL, fmtDate, fmtDateTime } from "../utils.js";
import { Err, Loading } from "../components/Alert.jsx";

const ago = (sec) =>
  sec < 60 ? "vừa xong" : `${Math.floor(sec / 60)} phút trước`;

export default function Traffic() {
  const [d, setD] = useState(null);
  const [err, setErr] = useState("");

  useEffect(() => {
    const load = () =>
      api("/admin/traffic")
        .then((r) => {
          setD(r);
          setErr("");
        })
        .catch((e) => setErr(e.message));
    load();
    const t = setInterval(load, 15000);
    return () => clearInterval(t);
  }, []);

  if (!d) return err ? <Err text={err} /> : <Loading />;

  return (
    <>
      <h1>Lưu lượng truy cập</h1>
      <Err text={err} />
      <div className="cards">
        <div className="kpi">
          <div className="l">Đang hoạt động</div>
          <div className="v">
            {d.onlineCount} / {d.totalAccounts} tài khoản
          </div>
        </div>
        <div className="kpi blue">
          <div className="l">Lượt đăng nhập hôm nay</div>
          <div className="v">{d.loginsToday}</div>
        </div>
        <div className="kpi blue">
          <div className="l">Người dùng đăng nhập hôm nay</div>
          <div className="v">{d.usersToday}</div>
        </div>
        <div className="kpi warn">
          <div className="l">Thao tác hôm nay</div>
          <div className="v">{d.actionsToday}</div>
        </div>
      </div>

      <div className="grid2">
        <div className="card">
          <h2>Người dùng đang hoạt động</h2>
          <p className="muted" style={{ marginTop: -4 }}>
            Tính là đang hoạt động nếu có thao tác hoặc đang mở trang trong{" "}
            {d.windowMinutes} phút gần nhất. Trang tự làm mới mỗi 15 giây.
          </p>
          <table className="t">
            <thead>
              <tr>
                <th>Tài khoản</th>
                <th>Vai trò</th>
                <th>Hoạt động lần cuối</th>
                <th>IP</th>
              </tr>
            </thead>
            <tbody>
              {d.online.map((u) => (
                <tr key={u.username}>
                  <td>
                    <span className="dot" />
                    <b>{u.username}</b>{" "}
                    <span className="muted">{u.fullName}</span>
                  </td>
                  <td>{ROLE_LABEL[u.role] || u.role}</td>
                  <td>
                    {fmtDateTime(u.lastSeen)}{" "}
                    <span className="muted">({ago(u.secondsAgo)})</span>
                  </td>
                  <td className="muted">{u.ip}</td>
                </tr>
              ))}
              {d.online.length === 0 && (
                <tr>
                  <td colSpan="4" className="c muted">
                    Hiện không có ai hoạt động
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
        <div className="card">
          <h2>7 ngày gần nhất</h2>
          <table className="t">
            <thead>
              <tr>
                <th>Ngày</th>
                <th className="r">Lượt đăng nhập</th>
                <th className="r">Số người dùng</th>
                <th className="r">Số thao tác</th>
              </tr>
            </thead>
            <tbody>
              {d.days.map((x) => (
                <tr key={x.date}>
                  <td>{fmtDate(x.date)}</td>
                  <td className="r">{x.logins}</td>
                  <td className="r">{x.users}</td>
                  <td className="r">{x.actions}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p className="muted">
            "Số thao tác" không tính đăng nhập và đăng xuất.
          </p>
        </div>
      </div>
    </>
  );
}
