import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { fmtDate, money } from '../utils.js';
import { Err, Loading } from '../components/Alert.jsx';

export default function ReceiptView() {
  const { id } = useParams();
  const [r, setR] = useState(null);
  const [err, setErr] = useState('');
  useEffect(() => { api('/receipts/' + id).then(setR).catch((e) => setErr(e.message)); }, [id]);
  if (err) return <Err text={err} />;
  if (!r) return <Loading />;
  return (
    <>
      <h1>Phiếu nhập {r.code}</h1>
      <div className="card">
        <p>Ngày nhập: <b>{fmtDate(r.receiptDate)}</b> &nbsp;|&nbsp; Nhà cung cấp: <b>{r.supplierName || '-'}</b> &nbsp;|&nbsp; Người lập: <b>{r.createdBy}</b></p>
        {r.note && <p>Ghi chú: {r.note}</p>}
      </div>
      <table className="t">
        <thead><tr><th>Mã</th><th>Tên sách</th><th className="r">Số lượng</th><th className="r">Giá nhập</th><th className="r">Thành tiền</th></tr></thead>
        <tbody>
          {r.lines.map((l) => (
            <tr key={l.bookCode}><td>{l.bookCode}</td><td>{l.bookName}</td><td className="r">{l.qty}</td>
              <td className="r">{money(l.importPrice)}</td><td className="r">{money(l.amount)}</td></tr>
          ))}
          <tr><td colSpan="4" className="r"><b>Tổng cộng</b></td><td className="r"><b>{money(r.total)}</b></td></tr>
        </tbody>
      </table>
      <p><Link className="btn" to="/receipts">Quay lại</Link></p>
    </>
  );
}
