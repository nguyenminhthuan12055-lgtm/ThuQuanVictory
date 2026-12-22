import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import { ROLE_LABEL, daysAgoISO, fmtDateTime, todayISO } from '../utils.js';
import { Err } from '../components/Alert.jsx';

const tagClass = (a) => (/Xóa|thất bại/.test(a) ? 'out' : /Lập|Thêm|Tạo|Trả/.test(a) ? 'ok' : /Sửa|Xuất/.test(a) ? 'low' : '');

export default function ActivityLog() {
  const [sp] = useSearchParams();
  const [users, setUsers] = useState([]);
  const [actions, setActions] = useState([]);
  const [f, setF] = useState({ user: sp.get('user') || '', action: '', from: daysAgoISO(6), to: todayISO(), q: '' });
  const [data, setData] = useState({ items: [], total: 0, page: 1, size: 50 });
  const [summary, setSummary] = useState([]);
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  const load = (page = 1, filters = f) => {
    const qs = new URLSearchParams({ page, size: 50 });
    Object.entries(filters).forEach(([k, v]) => { if (v) qs.set(k, v); });
    const sq = new URLSearchParams();
    ['user', 'from', 'to'].forEach((k) => { if (filters[k]) sq.set(k, filters[k]); });
    setBusy(true);
    api('/admin/activity?' + qs).then((d) => { setData(d); setErr(''); })
      .catch((e) => setErr(e.message)).finally(() => setBusy(false));
    api('/admin/activity/summary?' + sq).then(setSummary).catch(() => {});
  };

  useEffect(() => {
    api('/admin/users').then(setUsers).catch(() => {});
    api('/admin/activity/actions').then(setActions).catch(() => {});
    load(1);
    /* eslint-disable-next-line */
  }, []);

  const bind = (k) => ({ value: f[k], onChange: (e) => setF({ ...f, [k]: e.target.value }) });
  const pickUser = (u) => { const nf = { ...f, user: u, action: '' }; setF(nf); load(1, nf); };
  const pages = Math.max(1, Math.ceil(data.total / data.size));
  const who = users.find((u) => u.username === f.user);

  return (
    <>
      <h1>Nhật ký hoạt động</h1>
      <Err text={err} />

      <div className="card">
        <label>Chọn tài khoản để xem họ đã làm gì</label>
        <div className="chips">
          <button type="button" className={'chip' + (!f.user ? ' on' : '')} onClick={() => pickUser('')}>Tất cả tài khoản</button>
          {users.map((u) => (
            <button type="button" key={u.id} className={'chip' + (f.user === u.username ? ' on' : '')} onClick={() => pickUser(u.username)}>
              {u.username} <span className="muted">({ROLE_LABEL[u.role] || u.role})</span>
            </button>
          ))}
        </div>
        {summary.length > 0 && (
          <p style={{ margin: '12px 0 0' }}>
            <b>{who ? `${who.username} (${who.fullName})` : 'Tất cả tài khoản'}</b> trong khoảng đã chọn:{' '}
            {summary.map((s) => (
              <button type="button" key={s.action} className={'tag ' + tagClass(s.action)} style={{ cursor: 'pointer', border: 0, marginRight: 6 }}
                onClick={() => { const nf = { ...f, action: s.action }; setF(nf); load(1, nf); }}>
                {s.action}: {s.cnt}
              </button>
            ))}
          </p>
        )}
      </div>

      <form className="card row" onSubmit={(e) => { e.preventDefault(); load(1); }}>
        <div><label>Thao tác</label>
          <select {...bind('action')}><option value="">Tất cả</option>
            {actions.map((a) => <option key={a} value={a}>{a}</option>)}</select></div>
        <div><label>Từ ngày</label><input type="date" {...bind('from')} /></div>
        <div><label>Đến ngày</label><input type="date" {...bind('to')} /></div>
        <div><label>Tìm trong chi tiết</label><input placeholder="VD: FH0001, tên sách..." {...bind('q')} /></div>
        <div><button className="btn p" type="submit" disabled={busy}>Xem</button></div>
      </form>

      <table className="t">
        <thead><tr><th>Thời gian</th><th>Người dùng</th><th>Vai trò</th><th>Thao tác</th><th>Chi tiết</th><th>IP</th></tr></thead>
        <tbody>
          {data.items.map((r) => (
            <tr key={r.id}>
              <td style={{ whiteSpace: 'nowrap' }}>{fmtDateTime(r.createdAt)}</td>
              <td><b>{r.username || '-'}</b></td>
              <td>{ROLE_LABEL[r.role] || r.role || '-'}</td>
              <td style={{ whiteSpace: 'nowrap' }}><span className={'tag ' + tagClass(r.action)}>{r.action}</span></td>
              <td>{r.detail}</td>
              <td className="muted">{r.ip}</td>
            </tr>
          ))}
          {data.items.length === 0 && <tr><td colSpan="6" className="c muted">Không có thao tác nào trong bộ lọc này</td></tr>}
        </tbody>
      </table>

      <div className="pager">
        <button className="btn sm" disabled={busy || data.page <= 1} onClick={() => load(data.page - 1)}>‹ Trước</button>
        <span className="muted">Trang {data.page} / {pages} - {data.total} bản ghi (giờ Thành phố Hồ Chí Minh)</span>
        <button className="btn sm" disabled={busy || data.page >= pages} onClick={() => load(data.page + 1)}>Sau ›</button>
      </div>
    </>
  );
}
