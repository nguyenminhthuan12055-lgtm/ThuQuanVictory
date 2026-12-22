import { useEffect, useState } from 'react';
import { api, download } from '../api.js';
import { Err } from '../components/Alert.jsx';

export default function Reports() {
  const prev = new Date(); prev.setMonth(prev.getMonth() - 1);
  const [month, setMonth] = useState(prev.getMonth() + 1);
  const [year, setYear] = useState(prev.getFullYear());
  const [supplierId, setSupplierId] = useState('');
  const [sups, setSups] = useState([]);
  const [err, setErr] = useState('');
  useEffect(() => { api('/suppliers').then(setSups); }, []);

  const qs = () => `month=${month}&year=${year}` + (supplierId ? `&supplierId=${supplierId}` : '');
  const exportXlsx = async () => {
    setErr('');
    try { await download('/reports/export?' + qs(), `BAO_CAO_THU_QUAN_THANG_${String(month).padStart(2, '0')}_${year}.xlsx`); }
    catch (e) { setErr(e.message); }
  };

  return (
    <>
      <h1>Báo cáo chi tiết - Bảng tổng hợp hoạt động bán sách</h1>
      <Err text={err} />
      <div className="card row">
        <div><label>Tháng</label>
          <select value={month} onChange={(e) => setMonth(e.target.value)}>
            {Array.from({ length: 12 }, (_, i) => <option key={i + 1} value={i + 1}>Tháng {i + 1}</option>)}
          </select></div>
        <div><label>Năm</label><input type="number" style={{ width: 100 }} value={year} onChange={(e) => setYear(e.target.value)} /></div>
        <div><label>Nhà cung cấp</label>
          <select value={supplierId} onChange={(e) => setSupplierId(e.target.value)}><option value="">Tất cả nhà cung cấp</option>
            {sups.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}</select></div>
        <div style={{ flexDirection: 'row', gap: 8 }}>
          <a className="btn p" href={`/print/report?${qs()}`} target="_blank" rel="noreferrer">Xem &amp; in báo cáo</a>
          <button className="btn" onClick={exportXlsx}>Xuất Excel</button>
        </div>
      </div>
      <div className="card muted">
        Báo cáo in khổ A4 ngang, font Times New Roman, đúng các cột như file Excel mẫu. Tồn đầu kỳ được tính tự động từ tồn cuối kỳ của các tháng trước.
        Tên người ký và đơn vị có thể sửa trong mục Cấu hình.
      </div>
    </>
  );
}
