import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import { money } from '../utils.js';
import { Err } from '../components/Alert.jsx';

const emptyBuyer = { unit: '', name: '', tax: '', addr: '', phone: '', pay: 'TM/CK', acc: '' };

export default function Pos() {
  const nav = useNavigate();
  const [q, setQ] = useState('');
  const [found, setFound] = useState([]);
  const [cart, setCart] = useState([]);
  const [buyer, setBuyer] = useState(emptyBuyer);
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);
  const [hi, setHi] = useState(-1);   // dòng kết quả đang được đánh dấu (chọn bằng phím ↑ ↓)
  const inputRef = useRef(null);

  // tìm sách sau khi ngừng gõ 200ms
  useEffect(() => {
    const kw = q.trim();
    if (!kw) { setFound([]); return; }
    const t = setTimeout(() => {
      api('/books/search?q=' + encodeURIComponent(kw)).then(setFound).catch((e) => setErr(e.message));
    }, 200);
    return () => clearTimeout(t);
  }, [q]);

  // luôn đánh dấu kết quả đầu tiên để bấm Enter là thêm vào giỏ
  useEffect(() => { setHi(found.length ? 0 : -1); }, [found]);

  // thêm sách vào giỏ nhưng vẫn giữ con trỏ ở ô tìm kiếm để gõ tiếp
  const addAndStay = (b) => {
    add(b);
    if (inputRef.current) { inputRef.current.focus(); inputRef.current.select(); }
  };

  const add = (b) => {
    setErr('');
    setCart((c) => {
      const ex = c.find((l) => l.id === b.id);
      if (ex) {
        if (ex.qty >= b.stock) { setErr(`Chỉ còn ${b.stock} trong kho: ${b.name}`); return c; }
        return c.map((l) => (l.id === b.id ? { ...l, qty: l.qty + 1 } : l));
      }
      return [...c, { id: b.id, code: b.code, name: b.name, stock: b.stock, price: b.salePrice, qty: 1 }];
    });
  };

  const onKey = async (e) => {
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      e.preventDefault();
      if (!found.length) return;
      setHi((h) => (e.key === 'ArrowDown' ? Math.min(h + 1, found.length - 1) : Math.max(h - 1, 0)));
      return;
    }
    if (e.key !== 'Enter') return;
    e.preventDefault();
    const kw = q.trim();
    if (!kw) return;
    const r = await api('/books/search?q=' + encodeURIComponent(kw));
    setFound(r);
    // ưu tiên mã sách trùng khớp, rồi đến dòng đang đánh dấu, cuối cùng là kết quả đầu tiên
    const exact = r.find((b) => b.code.toLowerCase() === kw.toLowerCase());
    const hit = exact || (found.length === r.length && hi >= 0 ? r[hi] : null) || r[0];
    if (hit && hit.stock > 0) { add(hit); setQ(''); }
  };

  const setQty = (id, v) => {
    setCart((c) => c.map((l) => {
      if (l.id !== id) return l;
      let n = parseInt(v, 10);
      if (isNaN(n) || n < 1) n = 1;
      if (n > l.stock) { setErr(`Chỉ còn ${l.stock} trong kho: ${l.name}`); n = l.stock; }
      return { ...l, qty: n };
    }));
  };

  const total = cart.reduce((s, l) => s + l.qty * l.price, 0);
  const b = (k) => ({ value: buyer[k], onChange: (e) => setBuyer({ ...buyer, [k]: e.target.value }) });

  const pay = async () => {
    if (!cart.length) { setErr('Giỏ hàng đang trống'); return; }
    setBusy(true); setErr('');
    try {
      const r = await api('/invoices', {
        method: 'POST',
        body: {
          buyerName: buyer.name, buyerUnit: buyer.unit, buyerTaxCode: buyer.tax, buyerAddress: buyer.addr,
          buyerPhone: buyer.phone, paymentMethod: buyer.pay, buyerAccount: buyer.acc,
          lines: cart.map((l) => ({ bookId: l.id, qty: l.qty }))
        }
      });
      nav(`/print/invoice/${r.id}?auto=1`);
    } catch (x) { setErr(x.message); setBusy(false); }
  };

  return (
    <>
      <h1>Bán hàng</h1>
      <Err text={err} />
      <div className="pos">
        <div className="card">
          <label>Tìm sách theo mã hoặc tên (↑ ↓ để chọn dòng, Enter để thêm vào giỏ)</label>
          <input ref={inputRef} style={{ width: '100%' }} value={q} onChange={(e) => setQ(e.target.value)} onKeyDown={onKey}
                 placeholder="VD: FH0007, Family and Friends 3..." autoFocus autoComplete="off" />
          <div className="res" style={{ marginTop: 10 }}>
            <table className="t">
              <thead><tr><th>Mã sách</th><th>Tên sách</th><th>Thể loại</th><th>Nhà cung cấp</th><th className="r">Tồn kho</th><th className="r">Đơn giá</th><th></th></tr></thead>
              <tbody>
                {!q.trim() && <tr><td colSpan="7" className="muted c">Nhập từ khóa để tìm sách</td></tr>}
                {q.trim() && found.length === 0 && <tr><td colSpan="7" className="muted c">Không tìm thấy sách</td></tr>}
                {found.map((x, i) => (
                  <tr key={x.id} className={i === hi ? 'hl' : ''}>
                    <td>{x.code}</td><td>{x.name}</td><td>{x.categoryName}</td><td>{x.supplierName}</td>
                    <td className="r"><span className={'tag ' + (x.stock === 0 ? 'out' : x.stock <= x.minStock ? 'low' : 'ok')}>{x.stock}</span></td>
                    <td className="r">{money(x.salePrice)}</td>
                    <td><button className="btn sm p" disabled={x.stock === 0} onMouseDown={(e) => e.preventDefault()} onClick={() => addAndStay(x)}>Thêm</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
        <div>
          <div className="card">
            <h2>Giỏ hàng</h2>
            <table className="t">
              <thead><tr><th>Sách</th><th className="c">SL</th><th className="r">Đơn giá</th><th className="r">Thành tiền</th><th></th></tr></thead>
              <tbody>
                {cart.length === 0 && <tr><td colSpan="5" className="muted c">Chưa có sách nào</td></tr>}
                {cart.map((l) => (
                  <tr key={l.id}>
                    <td><b>{l.code}</b><br />{l.name}</td>
                    <td className="c"><input className="qty" type="number" min="1" max={l.stock} value={l.qty} onChange={(e) => setQty(l.id, e.target.value)} /></td>
                    <td className="r">{money(l.price)}</td><td className="r">{money(l.qty * l.price)}</td>
                    <td><button className="btn sm d" onClick={() => setCart(cart.filter((x) => x.id !== l.id))}>x</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
            <div className="rowline" style={{ marginTop: 14, marginBottom: 0 }}>
              <span>Tổng cộng</span><span className="big">{money(total)} đ</span>
            </div>
          </div>
          <div className="card">
            <h2>Thông tin người mua (in trên hóa đơn)</h2>
            <div className="grid2">
              <div className="full"><label>Tên đơn vị / khách hàng</label><input {...b('unit')} /></div>
              <div><label>Họ tên người mua</label><input {...b('name')} /></div>
              <div><label>Mã số thuế</label><input {...b('tax')} /></div>
              <div className="full"><label>Địa chỉ</label><input {...b('addr')} /></div>
              <div><label>Điện thoại</label><input {...b('phone')} /></div>
              <div><label>Hình thức thanh toán</label>
                <select {...b('pay')}><option>TM/CK</option><option>TM</option><option>CK</option></select></div>
              <div className="full"><label>Số tài khoản</label><input {...b('acc')} /></div>
            </div>
            <div style={{ marginTop: 14 }}>
              <button className="btn p" disabled={busy} onClick={pay}>{busy ? 'Đang xử lý...' : 'Thanh toán & in hóa đơn'}</button>{' '}
              <button className="btn" onClick={() => { setCart([]); setErr(''); }}>Xóa giỏ</button>
            </div>
          </div>
        </div>
      </div>
    </>
  );
}
