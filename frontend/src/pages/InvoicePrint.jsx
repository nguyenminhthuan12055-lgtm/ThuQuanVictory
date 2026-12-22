import { useEffect, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import { money } from '../utils.js';

// Trang in hóa đơn: bố cục theo hóa đơn mẫu (PDF), khổ A4 dọc, lặp phần đầu khi sang trang 2.
const CSS = `
  @page { size: A4 portrait; margin: 14mm 14mm 24mm 14mm;
          @bottom-right { content: "Trang " counter(page) " / " counter(pages); font: italic 9pt "Times New Roman", serif; color: #1f4e5f; } }
  .inv-wrap{font-family:"Times New Roman",Times,serif;font-size:12.5pt;color:#111;-webkit-print-color-adjust:exact;print-color-adjust:exact}
  .inv-wrap *{box-sizing:border-box}
  .inv-tools{max-width:210mm;margin:12px auto;display:flex;gap:8px;font-family:"Segoe UI",Arial,sans-serif}
  .inv-tools a,.inv-tools button{border:1px solid #bbb;background:#fff;padding:7px 14px;border-radius:5px;font-size:14px;cursor:pointer;color:#222;text-decoration:none}
  .inv-tools .p{background:#0a9d58;border-color:#0a9d58;color:#fff}
  .inv-sheet{position:relative;background:#fff}
  table.doc{width:100%;border-collapse:collapse;position:relative;z-index:1}
  table.doc thead{display:table-header-group}
  table.doc tr{page-break-inside:avoid}
  td.hd{padding:0;border:0}
  .title{text-align:center;position:relative;padding-top:2mm}
  .title h1{margin:0;font-size:23pt;color:#d3262c;letter-spacing:.3px}
  .title .b{font-weight:bold;font-size:12.5pt;margin-top:2mm}
  .title .i{font-style:italic;font-size:12pt;margin-top:1mm}
  .sym{position:absolute;right:0;top:3mm;font-size:12.5pt;line-height:1.6;text-align:left}
  .sym b{display:inline-block;width:19mm}
  .sym .no{color:#d3262c}
  .rule{border-top:2px solid #1f6f85;margin:3mm 0}
  .blk .rw{display:flex;margin:1.2mm 0;line-height:1.35}
  .blk .rw b.l{white-space:nowrap;margin-right:2mm}
  .blk .big{font-weight:bold;text-transform:uppercase}
  .blk .gap{display:inline-block;width:14mm}
  table.doc th{border:1px solid #1f6f85;padding:1.4mm 2mm;font-weight:bold;text-align:center}
  tr.th2 td{border:1px solid #1f6f85;text-align:center;padding:1mm 2mm}
  td.cell{border:1px solid #1f6f85;padding:1.4mm 2mm}
  td.cell.c{text-align:center}td.cell.r{text-align:right}
  tr.tot td{border:1px solid #1f6f85;padding:1.6mm 2mm}
  tr.words td{border:1px solid #1f6f85;padding:1.8mm 2mm}
  tr.sig td{padding:3mm 0 0;border:0}
  .sigs{display:flex;justify-content:space-between;text-align:center}
  .sigs>div{flex:1;min-height:42mm;position:relative}
  .sname{position:absolute;left:0;right:0;bottom:2mm;font-weight:bold}
  .sigs i{display:block;font-size:11.5pt}
  .frame{border:1.8mm double #2a7f93;pointer-events:none}
  .wm{pointer-events:none;border-radius:50%;background:repeating-radial-gradient(circle,rgba(42,127,147,.10) 0 .9mm,transparent .9mm 4.6mm)}
  .foot{font-size:9pt;font-style:italic;color:#1f4e5f}
  .foot .l1{border-bottom:1px dotted #555;padding-bottom:.6mm;margin-bottom:.6mm}
  @media screen{
    .inv-wrap{background:#e9edf1;min-height:100vh;padding-bottom:20px}
    .inv-sheet{width:210mm;min-height:297mm;margin:0 auto;padding:14mm 14mm 24mm;box-shadow:0 2px 14px rgba(0,0,0,.2)}
    .frame{position:absolute;top:5mm;left:5mm;right:5mm;bottom:5mm}
    .wm{position:absolute;left:50%;top:48%;width:125mm;height:125mm;margin:-62mm 0 0 -62mm}
    .foot{position:absolute;left:14mm;right:14mm;bottom:9mm}
  }
  @media print{
    .inv-tools{display:none}
    .inv-sheet{padding:0}
    .frame{position:fixed;top:-9mm;left:-9mm;right:-9mm;bottom:-9mm}
    .wm{position:fixed;left:50%;top:46%;width:125mm;height:125mm;margin:-62mm 0 0 -62mm}
    .foot{position:fixed;left:0;right:0;bottom:-19mm}
  }
`;

export default function InvoicePrint() {
  const { id } = useParams();
  const [sp] = useSearchParams();
  const [inv, setInv] = useState(null);
  const [err, setErr] = useState('');
  const { hasRole } = useAuth();

  useEffect(() => { api('/invoices/' + id).then(setInv).catch((e) => setErr(e.message)); }, [id]);
  useEffect(() => {
    if (inv && sp.get('auto')) { const t = setTimeout(() => window.print(), 500); return () => clearTimeout(t); }
  }, [inv, sp]);

  if (err) return <p style={{ padding: 20 }}>{err}</p>;
  if (!inv) return <p style={{ padding: 20 }}>Đang tải hóa đơn...</p>;

  const s = inv.seller || {};
  const [y, m, d] = inv.invoiceDate.split('-');
  const code = `${inv.series}-${String(inv.number).padStart(7, '0')}`;

  return (
    <div className="inv-wrap">
      <style>{CSS}</style>
      <div className="inv-tools">
        <button className="p" onClick={() => window.print()}>In hóa đơn</button>
        <Link to="/pos">Quay lại bán hàng</Link>
        {hasRole('ADMIN', 'MANAGER') && <Link to={`/invoices/${inv.id}`}>Chi tiết</Link>}
      </div>
      <div className="inv-sheet">
        <div className="frame" /><div className="wm" />
        <div className="foot">
          <div className="l1">Đơn vị cung cấp: {s['invoice.provider']}</div>
          <div>Tra cứu hóa đơn tại trung tâm - Mã tra cứu: {code}</div>
        </div>
        <table className="doc">
          <thead>
            <tr><td colSpan="6" className="hd">
              <div className="title">
                <h1>HÓA ĐƠN BÁN HÀNG</h1>
                <div className="b">Bản thể hiện của hóa đơn điện tử</div>
                <div className="b" style={{ fontWeight: 'normal' }}>Ngày {d} tháng {m} năm {y}</div>
                {s['invoice.taxAuthorityCode'] ? <div className="i">Mã của Cơ Quan Thuế: {s['invoice.taxAuthorityCode']}</div> : null}
                <div className="sym">
                  <div><b>Ký hiệu:</b> <span>{inv.series}</span></div>
                  <div><b>Số:</b> <span className="no">{inv.number}</span></div>
                </div>
              </div>
              <div className="rule" />
              <div className="blk">
                <div className="rw"><b className="l">Đơn vị bán hàng :</b><span className="big">{s['seller.name']}</span></div>
                <div className="rw"><b className="l">Mã số thuế :</b><span>{s['seller.taxCode']}</span></div>
                <div className="rw"><b className="l">Địa chỉ :</b><span>{s['seller.address']}</span></div>
                <div className="rw"><b className="l">Điện thoại :</b><span>{s['seller.phone']}</span></div>
                <div className="rw"><b className="l">Nhân viên bán hàng :</b><span>{inv.sellerName}</span></div>
                <div className="rw"><b className="l">Số tài khoản :</b>
                  <span>{s['seller.account']}{s['seller.account'] ? <b> - {s['seller.name']}</b> : null}</span></div>
                {s['seller.bank'] ? <div className="rw"><b className="l">Tại:</b><span>{s['seller.bank']}</span></div> : null}
              </div>
              <div className="rule" style={{ marginTop: '2mm' }} />
              <div className="blk">
                <div className="rw"><b className="l">Họ tên người mua hàng:</b><span>{inv.buyerName}</span></div>
                <div className="rw"><b className="l">Tên đơn vị:</b><span>{inv.buyerUnit}</span></div>
                <div className="rw"><b className="l">Mã số thuế:</b><span>{inv.buyerTaxCode}</span></div>
                <div className="rw"><b className="l">Địa chỉ:</b><span>{inv.buyerAddress}</span></div>
                <div className="rw"><b className="l">Điện thoại:</b><span>{inv.buyerPhone}</span></div>
                <div className="rw"><b className="l">Hình thức thanh toán:</b><span>{inv.paymentMethod}</span>
                  <span className="gap" /><b className="l">Số tài khoản:</b><span>{inv.buyerAccount}</span></div>
              </div>
              <div style={{ height: '2mm' }} />
            </td></tr>
            <tr>
              <th style={{ width: '11mm' }}>STT</th><th>Tên Hàng Hóa, Dịch Vụ</th><th style={{ width: '24mm' }}>Đơn Vị Tính</th>
              <th style={{ width: '21mm' }}>Số Lượng</th><th style={{ width: '27mm' }}>Đơn Giá</th><th style={{ width: '31mm' }}>Thành Tiền</th>
            </tr>
            <tr className="th2"><td>1</td><td>2</td><td>3</td><td>4</td><td>5</td><td>6 = 4 x 5</td></tr>
          </thead>
          <tbody>
            {inv.lines.map((l, i) => (
              <tr key={l.bookId}>
                <td className="cell c">{i + 1}</td>
                <td className="cell">{l.bookName}</td>
                <td className="cell c">{l.unit}</td>
                <td className="cell r">{money(l.qty)}</td>
                <td className="cell r">{money(l.unitPrice)}</td>
                <td className="cell r">{money(l.amount)}</td>
              </tr>
            ))}
            <tr className="tot"><td colSpan="5" style={{ textAlign: 'right' }}><b>Cộng tiền hàng hóa, dịch vụ:</b></td><td style={{ textAlign: 'right' }}>{money(inv.total)}</td></tr>
            <tr className="words"><td colSpan="6"><b>Số tiền viết bằng chữ:</b> {inv.totalInWords}</td></tr>
            <tr className="sig"><td colSpan="6">
              <div className="sigs">
                <div><b>Cơ quan thuế</b><i>(Chữ ký số)</i></div>
                <div><b>Người mua hàng</b><i>(Ký, ghi rõ họ tên)</i></div>
                <div><b>Người bán hàng</b><i>(Chữ ký số)</i><span className="sname">{inv.sellerName}</span></div>
              </div>
            </td></tr>
          </tbody>
        </table>
      </div>
    </div>
  );
}
