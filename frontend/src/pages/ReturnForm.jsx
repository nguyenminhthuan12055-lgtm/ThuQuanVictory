import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import { daysAgoISO, fmtDate, money, todayISO } from '../utils.js';
import { Err } from '../components/Alert.jsx';

// Trả sách: chọn hóa đơn đã bán, nhập số lượng khách trả lại cho từng sách.
export default function ReturnForm() {
  const nav = useNavigate();
  const [sp] = useSearchParams();
  const [from, setFrom] = useState(daysAgoISO(30));
  const [to, setTo] = useState(todayISO());
  const [kw, setKw] = useState('');
  const [list, setList] = useState([]);
  const [inv, setInv] = useState(null);
  const [qty, setQty] = useState({});      // id dòng hóa đơn -> số lượng trả
  const [reason, setReason] = useState('');
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);

  const loadList = () => api(`/invoices?from=${from}&to=${to}`).then(setList).catch((e) => setErr(e.message));
  const choose = (id) => api('/invoices/' + id).then((d) => { setInv(d); setQty({}); setErr(''); window.scrollTo(0, 0); }).catch((e) => setErr(e.message));

  useEffect(() => {
    loadList();
    if (sp.get('invoice')) choose(sp.get('invoice'));
    /* eslint-disable-next-line */
  }, []);

  const shown = list.filter((i) => {
    const s = `${i.series}-${i.number} ${i.number} ${i.buyerUnit || ''} ${i.buyerName || ''}`.toLowerCase();
    return s.includes(kw.trim().toLowerCase());
  });

  const set = (l, v) => {
    const remain = l.qty - l.returnedQty;
    let n = parseInt(v, 10);
    if (isNaN(n) || n < 0) n = 0;
    if (n > remain) n = remain;
    setQty({ ...qty, [l.id]: n });
  };

  const lines = inv ? inv.lines.filter((l) => (qty[l.id] || 0) > 0) : [];
  const refund = inv ? inv.lines.reduce((s, l) => s + (qty[l.id] || 0) * l.unitPrice, 0) : 0;

  const submit = async () => {
    if (!lines.length) { setErr('Chưa nhập số lượng sách cần trả'); return; }
    setBusy(true); setErr('');
    try {
      const r = await api('/returns', { method: 'POST', body: {
        invoiceId: inv.id, reason, lines: lines.map((l) => ({ invoiceLineId: l.id, qty: qty[l.id] }))
      } });
      nav('/returns/' + r.id);
    } catch (x) { setErr(x.message); setBusy(false); }
  };

  return (
    <>
      <h1>Lập phiếu trả sách</h1>
      <Err text={err} />

      {!inv && (
        <>
          <div className="card row">
            <div><label>Từ ngày</label><input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></div>
            <div><label>Đến ngày</label><input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></div>
            <div><button className="btn" onClick={loadList}>Tìm hóa đơn</button></div>
            <div style={{ flex: 1 }}><label>Lọc theo số hóa đơn hoặc người mua</label>
              <input style={{ width: '100%' }} value={kw} onChange={(e) => setKw(e.target.value)} placeholder="VD: 12 hoặc tên khách" /></div>
          </div>
          <table className="t">
            <thead><tr><th>Ký hiệu - Số</th><th>Ngày</th><th>Người mua</th><th className="r">Tổng tiền</th><th>Người bán</th><th></th></tr></thead>
            <tbody>
              {shown.map((i) => (
                <tr key={i.id}>
                  <td>{i.series}-{i.number}</td><td>{fmtDate(i.invoiceDate)}</td>
                  <td>{i.buyerUnit || i.buyerName || 'Khách lẻ'}</td><td className="r">{money(i.total)}</td><td>{i.sellerName}</td>
                  <td className="r"><button className="btn sm p" onClick={() => choose(i.id)}>Chọn</button></td>
                </tr>
              ))}
              {shown.length === 0 && <tr><td colSpan="6" className="c muted">Không có hóa đơn phù hợp</td></tr>}
            </tbody>
          </table>
        </>
      )}

      {inv && (
        <>
          <div className="card">
            <p style={{ marginTop: 0 }}>Hóa đơn <b>{inv.series}-{inv.number}</b> ngày <b>{fmtDate(inv.invoiceDate)}</b> · Người mua: <b>{inv.buyerUnit || inv.buyerName || 'Khách lẻ'}</b> · Người bán: <b>{inv.sellerName}</b></p>
            <button className="btn sm" onClick={() => setInv(null)}>Chọn hóa đơn khác</button>
          </div>
          <table className="t">
            <thead><tr><th>Mã</th><th>Tên sách</th><th className="r">Đã mua</th><th className="r">Đã trả</th><th className="r">Còn trả được</th><th className="r">Đơn giá</th><th className="c">SL trả</th><th className="r">Tiền hoàn</th></tr></thead>
            <tbody>
              {inv.lines.map((l) => {
                const remain = l.qty - l.returnedQty;
                const n = qty[l.id] || 0;
                return (
                  <tr key={l.id}>
                    <td>{l.bookCode}</td><td>{l.bookName}</td><td className="r">{l.qty}</td><td className="r">{l.returnedQty || ''}</td>
                    <td className="r">{remain}</td><td className="r">{money(l.unitPrice)}</td>
                    <td className="c"><input type="number" min="0" max={remain} disabled={remain === 0} style={{ width: 80 }} value={n || ''} placeholder="0" onChange={(e) => set(l, e.target.value)} /></td>
                    <td className="r">{n ? money(n * l.unitPrice) : ''}</td>
                  </tr>
                );
              })}
              <tr><td colSpan="7" className="r"><b>Tổng tiền hoàn lại cho khách</b></td><td className="r"><b>{money(refund)}</b></td></tr>
            </tbody>
          </table>
          <div className="card" style={{ marginTop: 14 }}>
            <label>Lý do trả sách (không bắt buộc)</label>
            <input style={{ width: '100%' }} value={reason} onChange={(e) => setReason(e.target.value)} placeholder="VD: sách bị lỗi in, mua nhầm..." />
            <div style={{ marginTop: 14 }}>
              <button className="btn p" disabled={busy || !lines.length} onClick={submit}>Xác nhận trả sách</button>{' '}
              <Link className="btn" to="/returns">Hủy</Link>
            </div>
            <p className="muted" style={{ marginBottom: 0 }}>Sách trả về được cộng lại vào tồn kho, doanh thu và số lượng bán được trừ tương ứng.</p>
          </div>
        </>
      )}
    </>
  );
}
