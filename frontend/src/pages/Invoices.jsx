import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { fmtDate, money, monthStartISO, todayISO } from '../utils.js';
import { Err } from '../components/Alert.jsx';

export default function Invoices() {
  const [from, setFrom] = useState(monthStartISO());
  const [to, setTo] = useState(todayISO());
  const [rows, setRows] = useState([]);
  const [err, setErr] = useState('');
  const load = () => api(`/invoices?from=${from}&to=${to}`).then(setRows).catch((e) => setErr(e.message));
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);
  return (
    <>
      <h1>Hóa đơn bán hàng</h1>
      <Err text={err} />
      <div className="card row">
        <div><label>Từ ngày</label><input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></div>
        <div><label>Đến ngày</label><input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></div>
        <div><button className="btn" onClick={load}>Xem</button></div>
      </div>
      <table className="t">
        <thead><tr><th>Ký hiệu</th><th>Số</th><th>Ngày</th><th>Người mua</th><th className="r">Tổng tiền</th><th>Người bán</th><th></th></tr></thead>
        <tbody>
          {rows.map((i) => (
            <tr key={i.id}>
              <td>{i.series}</td><td>{i.number}</td><td>{fmtDate(i.invoiceDate)}</td>
              <td>{i.buyerUnit || i.buyerName || 'Khách lẻ'}</td>
              <td className="r">{money(i.total)}</td><td>{i.sellerName}</td>
              <td className="r" style={{ whiteSpace: 'nowrap' }}>
                <Link className="btn sm" to={`/invoices/${i.id}`}>Xem</Link>{' '}
                <a className="btn sm p" href={`/print/invoice/${i.id}`} target="_blank" rel="noreferrer">In</a>
              </td>
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan="7" className="c muted">Không có hóa đơn trong khoảng thời gian này</td></tr>}
        </tbody>
      </table>
    </>
  );
}
