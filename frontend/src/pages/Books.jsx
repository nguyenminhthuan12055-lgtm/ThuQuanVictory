import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { money } from '../utils.js';
import { Err, Msg } from '../components/Alert.jsx';

export default function Books() {
  const [q, setQ] = useState('');
  const [cat, setCat] = useState('');
  const [sup, setSup] = useState('');
  const [cats, setCats] = useState([]);
  const [sups, setSups] = useState([]);
  const [rows, setRows] = useState([]);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const load = () => {
    const p = new URLSearchParams({ q });
    if (cat) p.set('cat', cat);
    if (sup) p.set('sup', sup);
    api('/books?' + p).then(setRows).catch((e) => setErr(e.message));
  };
  useEffect(() => {
    api('/categories').then(setCats); api('/suppliers').then(setSups);
    load(); /* eslint-disable-next-line */
  }, []);

  const del = async (b) => {
    if (!window.confirm(`Xóa / ngừng kinh doanh "${b.name}"?`)) return;
    try {
      const r = await api('/books/' + b.id, { method: 'DELETE' });
      setMsg(r.removed ? 'Đã xóa sách.' : 'Sách đã có giao dịch nên được chuyển sang trạng thái ngừng kinh doanh.');
      load();
    } catch (e) { setErr(e.message); }
  };

  return (
    <>
      <div className="rowline"><h1 style={{ margin: 0 }}>Danh mục sách</h1><Link className="btn p" to="/books/new">+ Thêm sách</Link></div>
      <Msg text={msg} /><Err text={err} />
      <form className="card row" onSubmit={(e) => { e.preventDefault(); load(); }}>
        <div><label>Tìm theo mã / tên</label><input value={q} onChange={(e) => setQ(e.target.value)} placeholder="VD: FH0001 hoặc Family" /></div>
        <div><label>Thể loại</label>
          <select value={cat} onChange={(e) => setCat(e.target.value)}><option value="">Tất cả</option>
            {cats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></div>
        <div><label>Nhà cung cấp</label>
          <select value={sup} onChange={(e) => setSup(e.target.value)}><option value="">Tất cả</option>
            {sups.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}</select></div>
        <div><button className="btn" type="submit">Lọc</button></div>
      </form>
      <table className="t">
        <thead><tr><th>Mã sách</th><th>Tên sách</th><th>Thể loại</th><th>Nhà cung cấp</th><th>ĐVT</th>
          <th className="r">Giá nhập</th><th className="r">Giá bán</th><th className="r">Tồn kho</th><th></th></tr></thead>
        <tbody>
          {rows.map((b) => (
            <tr key={b.id}>
              <td>{b.code}</td><td>{b.name}</td><td>{b.categoryName}</td><td>{b.supplierName}</td><td>{b.unit}</td>
              <td className="r">{money(b.importPrice)}</td><td className="r">{money(b.salePrice)}</td>
              <td className="r"><span className={'tag ' + (b.stock === 0 ? 'out' : b.stock <= b.minStock ? 'low' : 'ok')}>{b.stock}</span></td>
              <td className="r" style={{ whiteSpace: 'nowrap' }}>
                <Link className="btn sm" to={`/books/${b.id}`}>Sửa</Link>{' '}
                <button className="btn sm d" onClick={() => del(b)}>Xóa</button>
              </td>
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan="9" className="c muted">Không có sách phù hợp</td></tr>}
        </tbody>
      </table>
      <p className="muted">{rows.length} đầu sách</p>
    </>
  );
}
