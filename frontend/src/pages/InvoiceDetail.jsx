import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api } from '../api.js';
import { fmtDate, money } from '../utils.js';
import { Err, Loading } from '../components/Alert.jsx';

export default function InvoiceDetail() {
  const { id } = useParams();
  const [inv, setInv] = useState(null);
  const [err, setErr] = useState('');
  useEffect(() => { api('/invoices/' + id).then(setInv).catch((e) => setErr(e.message)); }, [id]);
  if (err) return <Err text={err} />;
  if (!inv) return <Loading />;
  const canReturn = inv.lines.some((l) => l.qty > l.returnedQty);
  return (
    <>
      <div className="rowline">
        <h1 style={{ margin: 0 }}>Hóa đơn {inv.series} - Số {inv.number}</h1>
        <div>
          {canReturn && <Link className="btn" to={`/returns/new?invoice=${inv.id}`}>Trả sách</Link>}{' '}
          <a className="btn p" href={`/print/invoice/${inv.id}`} target="_blank" rel="noreferrer">In hóa đơn</a>
        </div>
      </div>
      <div className="card">
        <p>Ngày: <b>{fmtDate(inv.invoiceDate)}</b> &nbsp;|&nbsp; Người bán: <b>{inv.sellerName}</b> &nbsp;|&nbsp; Thanh toán: <b>{inv.paymentMethod}</b></p>
        <p>Người mua: <b>{inv.buyerName}</b> &nbsp; Đơn vị: <b>{inv.buyerUnit}</b> &nbsp; MST: <b>{inv.buyerTaxCode}</b></p>
        <p>Địa chỉ: {inv.buyerAddress}</p>
      </div>
      <table className="t">
        <thead><tr><th>STT</th><th>Mã sách</th><th>Tên sách</th><th>ĐVT</th><th className="r">Số lượng</th><th className="r">Đã trả</th><th className="r">Đơn giá</th><th className="r">Thành tiền</th></tr></thead>
        <tbody>
          {inv.lines.map((l, i) => (
            <tr key={l.id}><td>{i + 1}</td><td>{l.bookCode}</td><td>{l.bookName}</td><td>{l.unit}</td>
              <td className="r">{l.qty}</td><td className="r">{l.returnedQty ? <span className="tag low">{l.returnedQty}</span> : ''}</td>
              <td className="r">{money(l.unitPrice)}</td><td className="r">{money(l.amount)}</td></tr>
          ))}
          <tr><td colSpan="7" className="r"><b>Cộng tiền hàng hóa, dịch vụ</b></td><td className="r"><b>{money(inv.total)}</b></td></tr>
        </tbody>
      </table>
      <p><i>Bằng chữ: {inv.totalInWords}</i></p>
      <p><Link className="btn" to="/invoices">Quay lại danh sách</Link></p>
    </>
  );
}
