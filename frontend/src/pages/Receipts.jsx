import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { fmtDate, money } from '../utils.js';
import { Err } from '../components/Alert.jsx';

export default function Receipts() {
  const [rows, setRows] = useState([]);
  const [err, setErr] = useState('');
  useEffect(() => { api('/receipts').then(setRows).catch((e) => setErr(e.message)); }, []);
  return (
    <>
      <div className="rowline"><h1 style={{ margin: 0 }}>Phiếu nhập kho</h1><Link className="btn p" to="/receipts/new">+ Lập phiếu nhập</Link></div>
      <Err text={err} />
      <table className="t">
        <thead><tr><th>Số phiếu</th><th>Ngày nhập</th><th>Nhà cung cấp</th><th className="r">Tổng tiền nhập</th><th>Người lập</th><th></th></tr></thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.id}><td>{r.code}</td><td>{fmtDate(r.receiptDate)}</td><td>{r.supplierName || '-'}</td>
              <td className="r">{money(r.total)}</td><td>{r.createdBy}</td>
              <td className="r"><Link className="btn sm" to={`/receipts/${r.id}`}>Xem</Link></td></tr>
          ))}
          {rows.length === 0 && <tr><td colSpan="6" className="c muted">Chưa có phiếu nhập nào</td></tr>}
        </tbody>
      </table>
    </>
  );
}
