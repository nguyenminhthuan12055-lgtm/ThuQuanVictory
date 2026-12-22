import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { money } from '../utils.js';
import { Err } from '../components/Alert.jsx';

const pad = (n) => String(n).padStart(2, '0');

// Nhãn kỳ thống kê hiển thị trên tiêu đề, lấy từ kết quả backend trả về
const periodLabel = (d) => {
  if (d.type === 'day') return `ngày ${pad(d.day)}/${pad(d.month)}/${d.year}`;
  if (d.type === 'month') return `tháng ${d.month}/${d.year}`;
  return `năm ${d.year}`;
};

export default function Stats() {
  const now = new Date();
  const [type, setType] = useState('day');
  const [day, setDay] = useState(now.getDate());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [year, setYear] = useState(now.getFullYear());
  const [d, setD] = useState(null);
  const [err, setErr] = useState('');

  // Số ngày của tháng đang chọn; nếu đổi sang tháng ngắn hơn thì ngày được thu về ngày cuối tháng
  const daysInMonth = new Date(Number(year) || now.getFullYear(), Number(month), 0).getDate();
  const dayEff = Math.min(Number(day), daysInMonth);

  const load = () => {
    if (!Number(year) || Number(year) < 1900) { setErr('Vui lòng nhập năm hợp lệ'); return; }
    setErr('');
    api(`/stats?type=${type}&year=${year}&month=${month}&day=${dayEff}`).then(setD).catch((e) => setErr(e.message));
  };
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);

  const sumQty = d ? d.products.reduce((s, p) => s + Number(p.qty), 0) : 0;

  return (
    <>
      <h1>Thống kê doanh thu và đầu sách bán chạy</h1>
      <Err text={err} />
      <div className="card row">
        <div><label>Thống kê theo</label>
          <select value={type} onChange={(e) => setType(e.target.value)}>
            <option value="day">Ngày</option><option value="month">Tháng</option><option value="year">Năm</option>
          </select></div>
        <div><label>Ngày</label>
          <select value={dayEff} disabled={type !== 'day'} onChange={(e) => setDay(e.target.value)}>
            {Array.from({ length: daysInMonth }, (_, i) => <option key={i + 1} value={i + 1}>{i + 1}</option>)}
          </select></div>
        <div><label>Tháng</label>
          <select value={month} disabled={type === 'year'} onChange={(e) => setMonth(e.target.value)}>
            {Array.from({ length: 12 }, (_, i) => <option key={i + 1} value={i + 1}>{i + 1}</option>)}
          </select></div>
        <div><label>Năm</label><input type="number" style={{ width: 100 }} value={year} onChange={(e) => setYear(e.target.value)} /></div>
        <div><button className="btn p" onClick={load}>Xem</button></div>
      </div>
      {d && (
        <>
          <div className="kpi" style={{ maxWidth: 320, marginBottom: 16 }}>
            <div className="l">Tổng doanh thu {periodLabel(d)}</div><div className="v">{money(d.total)} đ</div>
          </div>
          <div className="grid2">
            <div className="card">
              <h2>Doanh thu {periodLabel(d)}</h2>
              <div style={{ maxHeight: 560, overflowY: 'auto' }}>
                <table className="t">
                  <thead><tr><th>STT</th><th>Mã</th><th>Tên sách</th><th className="r">SL bán</th><th className="r">Doanh thu</th></tr></thead>
                  <tbody>
                    {d.products.map((p, i) => (
                      <tr key={p.code}><td>{i + 1}</td><td>{p.code}</td><td>{p.name}</td><td className="r">{p.qty}</td><td className="r">{money(p.revenue)}</td></tr>
                    ))}
                    {d.products.length === 0 && <tr><td colSpan="5" className="c muted">Không có sách nào được bán trong kỳ này</td></tr>}
                    {d.products.length > 0 && (
                      <tr><td colSpan="3" className="r"><b>Tổng cộng ({d.products.length} đầu sách)</b></td>
                        <td className="r"><b>{money(sumQty)}</b></td><td className="r"><b>{money(d.total)}</b></td></tr>
                    )}
                  </tbody>
                </table>
              </div>
            </div>
            <div className="card">
              <h2>Top 10 đầu sách bán chạy</h2>
              <table className="t">
                <thead><tr><th>Mã</th><th>Tên sách</th><th className="r">SL</th><th className="r">Doanh thu</th></tr></thead>
                <tbody>
                  {d.top.map((b) => (
                    <tr key={b.code}><td>{b.code}</td><td>{b.name}</td><td className="r">{b.qty}</td><td className="r">{money(b.revenue)}</td></tr>
                  ))}
                  {d.top.length === 0 && <tr><td colSpan="4" className="c muted">Chưa có dữ liệu</td></tr>}
                </tbody>
              </table>
            </div>
          </div>
          <p className="muted">Doanh thu tính theo sổ kho, gồm cả số liệu bán tháng 09/2026 đã nhập từ file Excel và các hóa đơn lập trên hệ thống.</p>
        </>
      )}
    </>
  );
}
