import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { fmtDate, money } from '../utils.js';
import { Err } from '../components/Alert.jsx';

export default function Returns() {
  const [rows, setRows] = useState([]);
  const [err, setErr] = useState('');
  useEffect(() => { api('/returns').then(setRows).catch((e) => setErr(e.message)); }, []);
  return (
    <>
      <div className="rowline"><h1 style={{ margin: 0 }}>Trả sách</h1><Link className="btn p" to="/returns/new">+ Lập phiếu trả sách</Link></div>
      <Err text={err} />
      <table className="t">
        <thead><tr><th>Số phiếu</th><th>Ngày trả</th><th>Hóa đơn gốc</th><th className="r">Tiền hoàn</th><th>Lý do</th><th>Người lập</th><th></th></tr></thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.id}>
              <td>{r.code}</td><td>{fmtDate(r.returnDate)}</td>
              <td><Link to={`/invoices/${r.invoiceId}`}>{r.invoiceNo}</Link></td>
              <td className="r">{money(r.total)}</td><td>{r.reason}</td><td>{r.createdBy}</td>
              <td className="r"><Link className="btn sm" to={`/returns/${r.id}`}>Xem</Link></td>
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan="7" className="c muted">Chưa có phiếu trả sách nào</td></tr>}
        </tbody>
      </table>
    </>
  );
}
