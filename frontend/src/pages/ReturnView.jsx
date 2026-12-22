import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { fmtDate, fmtDateTime, money } from '../utils.js';
import { Err, Loading } from '../components/Alert.jsx';

export default function ReturnView() {
  const { id } = useParams();
  const [r, setR] = useState(null);
  const [err, setErr] = useState('');
  useEffect(() => { api('/returns/' + id).then(setR).catch((e) => setErr(e.message)); }, [id]);
  if (err) return <Err text={err} />;
  if (!r) return <Loading />;
  return (
    <>
      <h1>Phiếu trả sách {r.code}</h1>
      <div className="card">
        <p>Ngày trả: <b>{fmtDate(r.returnDate)}</b>{r.createdAt && <> ({fmtDateTime(r.createdAt)})</>} &nbsp;|&nbsp; Hóa đơn gốc: <Link to={`/invoices/${r.invoiceId}`}><b>{r.invoiceNo}</b></Link> &nbsp;|&nbsp; Người lập: <b>{r.createdBy}</b></p>
        {r.reason && <p>Lý do: {r.reason}</p>}
      </div>
      <table className="t">
        <thead><tr><th>Mã</th><th>Tên sách</th><th className="r">SL trả</th><th className="r">Đơn giá</th><th className="r">Tiền hoàn</th></tr></thead>
        <tbody>
          {r.lines.map((l) => (
            <tr key={l.bookCode}><td>{l.bookCode}</td><td>{l.bookName}</td><td className="r">{l.qty}</td><td className="r">{money(l.unitPrice)}</td><td className="r">{money(l.amount)}</td></tr>
          ))}
          <tr><td colSpan="4" className="r"><b>Tổng tiền hoàn lại</b></td><td className="r"><b>{money(r.total)}</b></td></tr>
        </tbody>
      </table>
      <p><Link className="btn" to="/returns">Quay lại</Link></p>
    </>
  );
}
