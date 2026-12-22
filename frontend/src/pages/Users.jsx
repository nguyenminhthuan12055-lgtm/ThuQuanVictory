import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { ROLE_LABEL } from '../utils.js';
import { Err, Msg } from '../components/Alert.jsx';

const ROLES = ['ADMIN', 'MANAGER', 'STAFF'];

export default function Users() {
  const [users, setUsers] = useState([]);
  const [edit, setEdit] = useState({});
  const [nu, setNu] = useState({ username: '', fullName: '', password: '', role: 'STAFF' });
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = () => api('/admin/users').then((r) => {
    setUsers(r); setEdit(Object.fromEntries(r.map((u) => [u.id, { fullName: u.fullName, role: u.role, enabled: u.enabled, password: '' }])));
  }).catch((e) => setErr(e.message));
  useEffect(() => { load(); }, []);

  const run = async (fn, ok) => { setMsg(''); setErr(''); try { await fn(); setMsg(ok); load(); } catch (e) { setErr(e.message); } };
  const set = (id, k, v) => setEdit({ ...edit, [id]: { ...edit[id], [k]: v } });

  return (
    <>
      <h1>Quản lý tài khoản</h1>
      <Msg text={msg} /><Err text={err} />
      <form className="card row" onSubmit={(e) => {
        e.preventDefault();
        run(async () => { await api('/admin/users', { method: 'POST', body: nu }); setNu({ username: '', fullName: '', password: '', role: 'STAFF' }); }, 'Đã tạo tài khoản');
      }}>
        <div><label>Tên đăng nhập</label><input value={nu.username} onChange={(e) => setNu({ ...nu, username: e.target.value })} required /></div>
        <div><label>Họ tên</label><input value={nu.fullName} onChange={(e) => setNu({ ...nu, fullName: e.target.value })} required /></div>
        <div><label>Mật khẩu (từ 6 ký tự)</label><input type="password" value={nu.password} onChange={(e) => setNu({ ...nu, password: e.target.value })} required /></div>
        <div><label>Vai trò</label>
          <select value={nu.role} onChange={(e) => setNu({ ...nu, role: e.target.value })}>{ROLES.map((r) => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}</select></div>
        <div><button className="btn p" type="submit">+ Tạo tài khoản</button></div>
      </form>
      <table className="t">
        <thead><tr><th>Tên đăng nhập</th><th>Họ tên</th><th>Vai trò</th><th>Hoạt động</th><th>Đặt lại mật khẩu</th><th></th><th>Nhật ký</th></tr></thead>
        <tbody>
          {users.map((u) => edit[u.id] && (
            <tr key={u.id}>
              <td><b>{u.username}</b></td>
              <td><input value={edit[u.id].fullName} onChange={(e) => set(u.id, 'fullName', e.target.value)} /></td>
              <td><select value={edit[u.id].role} onChange={(e) => set(u.id, 'role', e.target.value)}>{ROLES.map((r) => <option key={r} value={r}>{ROLE_LABEL[r]}</option>)}</select></td>
              <td><input type="checkbox" checked={edit[u.id].enabled} onChange={(e) => set(u.id, 'enabled', e.target.checked)} /></td>
              <td><input type="password" placeholder="Để trống nếu không đổi" value={edit[u.id].password} onChange={(e) => set(u.id, 'password', e.target.value)} /></td>
              <td><button className="btn sm p" onClick={() => run(() => api('/admin/users/' + u.id, { method: 'PUT', body: edit[u.id] }), 'Đã cập nhật ' + u.username)}>Lưu</button></td>
              <td><Link className="btn sm" to={`/admin/activity?user=${u.username}`}>Xem hoạt động</Link></td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="muted">Tài khoản đang đăng nhập không thể tự khóa hoặc tự hạ quyền chính mình.</p>
    </>
  );
}
