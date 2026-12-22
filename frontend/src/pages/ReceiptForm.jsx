import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { money, todayISO } from '../utils.js';
import { Err } from '../components/Alert.jsx';

// Nhập kho: hiện toàn bộ sách, chỉ cần gõ số lượng nhập vào ô của từng sách.
export default function ReceiptForm() {
  const nav = useNavigate();
  const [books, setBooks] = useState([]);
  const [cats, setCats] = useState([]);
  const [sups, setSups] = useState([]);
  const [q, setQ] = useState('');
  const [cat, setCat] = useState('');
  const [supplierId, setSupplierId] = useState('');      // vừa lọc danh sách vừa ghi trên phiếu
  const [onlyEntered, setOnlyEntered] = useState(false);
  const [date, setDate] = useState(todayISO());
  const [note, setNote] = useState('');
  const [qty, setQty] = useState({});                     // id sách -> số lượng nhập
  const [price, setPrice] = useState({});                 // id sách -> giá nhập sửa tay (mặc định: giá nhập hiện tại)
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);
  const tableRef = useRef(null);

  useEffect(() => {
    api('/books').then(setBooks).catch((e) => setErr(e.message));
    api('/categories').then(setCats).catch(() => {});
    api('/suppliers').then(setSups).catch(() => {});
  }, []);

  const kw = q.trim().toLowerCase();
  const shown = books.filter((b) =>
    (!cat || String(b.categoryId) === cat) &&
    (!supplierId || String(b.supplierId) === supplierId) &&
    (!kw || b.code.toLowerCase().includes(kw) || b.name.toLowerCase().includes(kw)) &&
    (!onlyEntered || (qty[b.id] || 0) > 0));

  const priceOf = (b) => (price[b.id] !== undefined ? price[b.id] : b.importPrice);
  const entered = books.filter((b) => (qty[b.id] || 0) > 0);
  const totalQty = entered.reduce((s, b) => s + qty[b.id], 0);
  const totalMoney = entered.reduce((s, b) => s + qty[b.id] * priceOf(b), 0);

  const setNum = (setter, id, v) => setter((m) => ({ ...m, [id]: Math.max(0, parseInt(v, 10) || 0) }));

  // Enter ở ô số lượng: chuyển xuống ô số lượng của dòng kế tiếp
  const onKey = (e) => {
    if (e.key !== 'Enter') return;
    e.preventDefault();
    const next = e.target.closest('tr').nextElementSibling;
    const input = next && next.querySelector('input[data-qty]');
    if (input) { input.focus(); input.select(); }
  };

  const save = async () => {
    if (!entered.length) { setErr('Chưa nhập số lượng cho sách nào'); return; }
    setBusy(true); setErr('');
    try {
      const r = await api('/receipts', { method: 'POST', body: {
        supplierId: supplierId ? Number(supplierId) : null, receiptDate: date, note,
        lines: entered.map((b) => ({ bookId: b.id, qty: qty[b.id], importPrice: priceOf(b) }))
      } });
      nav('/receipts/' + r.id);
    } catch (x) { setErr(x.message); setBusy(false); }
  };

  return (
    <>
      <h1>Lập phiếu nhập kho</h1>
      <Err text={err} />
      <div className="card row">
        <div><label>Nhà cung cấp (lọc danh sách và ghi trên phiếu)</label>
          <select value={supplierId} onChange={(e) => setSupplierId(e.target.value)}><option value="">Tất cả nhà cung cấp</option>
            {sups.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}</select></div>
        <div><label>Thể loại</label>
          <select value={cat} onChange={(e) => setCat(e.target.value)}><option value="">Tất cả</option>
            {cats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></div>
        <div><label>Tìm theo mã / tên</label><input value={q} onChange={(e) => setQ(e.target.value)} placeholder="VD: FH0001 hoặc Family" /></div>
        <div><label>Ngày nhập</label><input type="date" value={date} onChange={(e) => setDate(e.target.value)} /></div>
        <div style={{ flex: 1 }}><label>Ghi chú</label><input style={{ width: '100%' }} value={note} onChange={(e) => setNote(e.target.value)} /></div>
      </div>

      <div className="card rowline" style={{ position: 'sticky', top: 0, zIndex: 5 }}>
        <div>
          Đã nhập <b>{entered.length}</b> đầu sách · tổng <b>{money(totalQty)}</b> quyển · thành tiền <b>{money(totalMoney)} đ</b>
          <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, marginLeft: 18, color: 'inherit', fontSize: 14 }}>
            <input type="checkbox" checked={onlyEntered} onChange={(e) => setOnlyEntered(e.target.checked)} /> Chỉ hiện sách đã nhập số lượng
          </label>
        </div>
        <div>
          <button className="btn p" disabled={busy || !entered.length} onClick={save}>Lưu phiếu nhập</button>{' '}
          <Link className="btn" to="/receipts">Hủy</Link>
        </div>
      </div>

      <table className="t" ref={tableRef}>
        <thead><tr><th>Mã</th><th>Tên sách</th><th>Thể loại</th><th>Nhà cung cấp</th><th className="r">Tồn hiện tại</th>
          <th className="r">Giá nhập</th><th className="c">Số lượng nhập</th><th className="r">Thành tiền</th></tr></thead>
        <tbody>
          {shown.map((b) => {
            const n = qty[b.id] || 0;
            return (
              <tr key={b.id} className={n > 0 ? 'hl' : ''}>
                <td>{b.code}</td><td>{b.name}</td><td>{b.categoryName}</td><td>{b.supplierName}</td>
                <td className="r"><span className={'tag ' + (b.stock === 0 ? 'out' : b.stock <= b.minStock ? 'low' : 'ok')}>{b.stock}</span></td>
                <td className="r"><input type="number" min="0" step="500" style={{ width: 100 }} value={priceOf(b)} onChange={(e) => setNum(setPrice, b.id, e.target.value)} /></td>
                <td className="c"><input data-qty type="number" min="0" style={{ width: 90 }} placeholder="0" value={n || ''}
                  onChange={(e) => setNum(setQty, b.id, e.target.value)} onKeyDown={onKey} onFocus={(e) => e.target.select()} /></td>
                <td className="r">{n ? money(n * priceOf(b)) : ''}</td>
              </tr>
            );
          })}
          {shown.length === 0 && <tr><td colSpan="8" className="c muted">Không có sách phù hợp bộ lọc</td></tr>}
        </tbody>
      </table>
    </>
  );
}
